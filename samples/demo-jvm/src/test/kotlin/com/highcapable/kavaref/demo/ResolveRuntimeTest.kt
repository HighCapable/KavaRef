/*
 * KavaRef - A modernizing Java reflection with Kotlin.
 * Copyright (C) 2019 HighCapable
 * https://github.com/HighCapable/KavaRef
 *
 * Apache License Version 2.0
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * This file is created by fankes on 2026/12/7.
 */
package com.highcapable.kavaref.demo

import com.highcapable.kavaref.resolver.processor.MemberProcessor
import com.highcapable.kavaref.runtime.annotation.InternalApi
import com.highcapable.kavaref.runtime.internal.ResolveConfiguration
import com.highcapable.kavaref.runtime.internal.ResolveContext
import com.highcapable.kavaref.runtime.internal.ResolveRuntime
import com.highcapable.kavaref.runtime.internal.plan.base.ResolvePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Member
import java.lang.reflect.Method

/**
 * Dependency-side filter plans execute through the common runtime and return usable bound resolvers.
 */
@OptIn(InternalApi::class)
class ResolveRuntimeTest {

    private class Configuration<T : Any>(
        override val declaringClass: Class<T>,
        override val memberInstance: T,
        override val processorResolver: MemberProcessor.Resolver? = null
    ) : ResolveConfiguration<T> {

        override val superclass = ResolveConfiguration.Superclass.NO
        override val optional = ResolveConfiguration.Optional.NO
    }

    private class Plan<T : Any, M : Member>(
        override val configuration: ResolveConfiguration<T>,
        private val predicate: (M) -> Boolean,
        private val validation: (ResolveContext) -> Unit = {}
    ) : ResolvePlan<T, M> {

        override val superclass = configuration.superclass
        override val superclassFilter: ((Class<*>) -> Boolean)? = null

        override fun validate(context: ResolveContext) = validation(context)

        override fun filter(candidates: List<M>, context: ResolveContext) = candidates.filter(predicate)

        override fun describe() = emptyMap<String, Any?>()
    }

    @Test
    fun dependencyPlansReturnCallableResolversWithConfiguredInstance() {
        val target = HandlerFixtures.Target("runtime")
        val configuration = Configuration(HandlerFixtures.Target::class.java, target)
        val methodPlan = Plan<HandlerFixtures.Target, Method>(configuration, { it.name == "greet" })
        val fieldPlan = Plan<HandlerFixtures.Target, Field>(configuration, { it.name == "value" })
        val constructorPlan = Plan<HandlerFixtures.Target, Constructor<HandlerFixtures.Target>>(configuration, { it.parameterCount == 0 })

        val method = ResolveRuntime.executor.methods(methodPlan).single()
        val field = ResolveRuntime.executor.fields(fieldPlan).single()
        val constructor = ResolveRuntime.executor.constructors(constructorPlan).single()

        assertEquals("hi runtime", method.invoke<String>("hi "))
        field.set("runtime value")
        assertEquals("runtime value", field.get<String>())
        assertThrows(IllegalStateException::class.java) { method.of(HandlerFixtures.Target("other")) }
        assertThrows(IllegalStateException::class.java) { field.of(HandlerFixtures.Target("other")) }
        val created = constructor.create()
        val createdConfiguration = Configuration(HandlerFixtures.Target::class.java, created)
        val createdMethod = ResolveRuntime.executor.methods(Plan(createdConfiguration, { it.name == "greet" })).single()
        assertEquals("hi created", createdMethod.invoke<String>("hi "))
    }

    @Test
    fun invalidPlansFailBeforeAnyMemberEnumerationOrFiltering() {
        var enumerations = 0
        var filters = 0
        val source = object : MemberProcessor.Resolver() {
            override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>) =
                super.getDeclaredMethods(declaringClass).also { enumerations++ }

            override fun <T : Any> getDeclaredFields(declaringClass: Class<T>) =
                super.getDeclaredFields(declaringClass).also { enumerations++ }

            override fun <T : Any> getDeclaredConstructors(declaringClass: Class<T>) =
                super.getDeclaredConstructors(declaringClass).also { enumerations++ }
        }
        val configuration = Configuration(HandlerFixtures.Target::class.java, HandlerFixtures.Target("invalid"), source)
        val validation: (ResolveContext) -> Unit = { throw IllegalArgumentException("invalid plan") }
        val predicate: (Member) -> Boolean = { filters++; true }
        val methods = Plan<HandlerFixtures.Target, Method>(configuration, predicate, validation)
        val fields = Plan<HandlerFixtures.Target, Field>(configuration, predicate, validation)
        val constructors = Plan<HandlerFixtures.Target, Constructor<HandlerFixtures.Target>>(configuration, predicate, validation)

        val methodFailure = assertThrows(IllegalArgumentException::class.java) { ResolveRuntime.executor.methods(methods) }
        val fieldFailure = assertThrows(IllegalArgumentException::class.java) { ResolveRuntime.executor.fields(fields) }
        val constructorFailure = assertThrows(IllegalArgumentException::class.java) { ResolveRuntime.executor.constructors(constructors) }

        assertEquals("invalid plan", methodFailure.message)
        assertEquals("invalid plan", fieldFailure.message)
        assertEquals("invalid plan", constructorFailure.message)
        assertEquals(0, enumerations)
        assertEquals(0, filters)
    }
}