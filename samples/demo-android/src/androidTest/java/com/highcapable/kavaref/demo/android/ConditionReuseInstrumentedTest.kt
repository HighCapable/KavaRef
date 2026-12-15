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
 * This file is created by fankes on 2026/10/9.
 */
package com.highcapable.kavaref.demo.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.ConstructorCondition
import com.highcapable.kavaref.condition.FieldCondition
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.condition.extension.mergeWith
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.resolver.processor.MemberProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * Conditions preserve filters, observe shared configuration changes and bind configuration only once.
 */
@RunWith(AndroidJUnit4::class)
class ConditionReuseInstrumentedTest {

    private fun names(condition: MethodCondition<ConditionReuseFixtures>) =
        ConditionReuseFixtures::class.resolve().method(condition).map { it.self.name }

    private fun staticOnly() = MethodCondition<ConditionReuseFixtures>().modifiers { Modifiers.STATIC in it }

    private fun throwingOnly() = MethodCondition<ConditionReuseFixtures>().emptyExceptionTypesNot()

    @Test
    fun conditionsObserveOptionalEnabledAfterCreation() {
        val scope = ResolverFixtures::class.resolve()
        val method = scope.method().name("missing")
        val field = scope.field().name("missing")
        val constructor = scope.constructor().parameters(String::class)
        assertThrows(NoSuchMethodException::class.java) { method.build() }
        assertThrows(NoSuchFieldException::class.java) { field.build() }
        assertThrows(NoSuchMethodException::class.java) { constructor.build() }

        scope.optional(silent = true)

        assertEquals(0, method.build().size)
        assertEquals(0, field.build().size)
        assertEquals(0, constructor.build().size)
    }

    @Test
    fun conditionsObserveProcessorReplacedAfterCreation() {
        val scope = ResolverFixtures::class.resolve().optional(silent = true).processor(object : MemberProcessor.Resolver() {
            override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>) = emptyList<Method>()

            override fun <T : Any> getDeclaredFields(declaringClass: Class<T>) = emptyList<Field>()

            override fun <T : Any> getDeclaredConstructors(declaringClass: Class<T>) = emptyList<Constructor<T>>()
        })
        val method = scope.method().name("staticValue")
        val field = scope.field().name("number")
        val constructor = scope.constructor().emptyParameters()
        assertEquals(0, method.build().size)
        assertEquals(0, field.build().size)
        assertEquals(0, constructor.build().size)

        scope.processor(MemberProcessor.Resolver())

        assertEquals("static", method.build().single().invoke<String>())
        val target = constructor.build().single().create()
        assertEquals(1, field.build().single().of(target).get<Int>())
    }

    @Test
    fun globalProcessorIsReadAtExecutionUnlessExplicitlyConfigured() {
        fun source(name: String) = object : MemberProcessor.Resolver() {
            override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>) =
                super.getDeclaredMethods(declaringClass).filter { it.name == name }
        }
        val previous = MemberProcessor.globalResolver
        val staticSource = source("staticValue")
        val instanceSource = source("instanceValue")
        try {
            MemberProcessor.globalResolver = staticSource
            val scopeCondition = ConditionReuseFixtures::class.resolve().method()
            val configuration = MemberCondition.Configuration(ConditionReuseFixtures::class.java)
            val standalone = MethodCondition<ConditionReuseFixtures>()
            val explicit = ConditionReuseFixtures::class.resolve().processor(staticSource).method()

            MemberProcessor.globalResolver = instanceSource

            assertEquals(listOf("instanceValue"), scopeCondition.build().map { it.self.name })
            assertEquals(listOf("instanceValue"), standalone.build(configuration).map { it.self.name })
            assertEquals(listOf("staticValue"), explicit.build().map { it.self.name })

            MemberProcessor.globalResolver = staticSource

            assertEquals(listOf("staticValue"), scopeCondition.build().map { it.self.name })
            assertEquals(listOf("staticValue"), standalone.build().map { it.self.name })
        } finally {
            MemberProcessor.globalResolver = previous
        }
    }

    @Test
    fun configurationCannotBeReboundButCopyCanUseAnotherInstance() {
        val first = ResolverFixtures().apply { number = 7 }
        val second = ResolverFixtures().apply { number = 19 }
        val firstConfiguration = MemberCondition.Configuration(ResolverFixtures::class.java, memberInstance = first)
        val secondConfiguration = MemberCondition.Configuration(ResolverFixtures::class.java, memberInstance = second)
        val condition = FieldCondition<ResolverFixtures>().name("number")
        val original = condition.build(firstConfiguration).single()

        assertThrows(IllegalStateException::class.java) { condition.build(secondConfiguration) }
        val copied = condition.copy().build(secondConfiguration).single()
        copied.set(23)

        assertEquals(7, original.get<Int>())
        assertEquals(7, condition.build().single().get<Int>())
        assertEquals(23, second.number)
    }

    @Test
    fun emptyParameterCollectionsLeaveSignaturesUnrestricted() {
        val scope = HandlerFixtures.Target::class.resolve()

        val methods = scope.method { parameters(); parametersNot(); genericParameters(); genericParametersNot() }
        val constructors = scope.constructor { parameters(); parametersNot(); genericParameters(); genericParametersNot() }

        assertEquals(listOf("greet", "hidden"), methods.map { it.self.name }.sorted())
        assertEquals(listOf(0, 1), constructors.map { it.self.parameterTypes.size }.sorted())
        assertEquals(listOf("hidden"), scope.method { emptyParameters() }.map { it.self.name })
        assertEquals(listOf(0), scope.constructor { emptyParameters() }.map { it.self.parameterTypes.size })
    }

    @Test
    fun reusedConditionsObservePopulatedAndClearedFilters() {
        val condition = HandlerFixtures.Target::class.resolve().constructor()
        assertEquals(listOf(0, 1), condition.build().map { it.self.parameterTypes.size }.sorted())

        condition.parameters += String::class

        assertEquals(listOf(1), condition.build().map { it.self.parameterTypes.size })

        condition.parameters.clear()
        condition.parameterCount = 0

        assertEquals(listOf(0), condition.build().map { it.self.parameterTypes.size })

        condition.parameterCount = null

        assertEquals(listOf(0, 1), condition.build().map { it.self.parameterTypes.size }.sorted())
    }

    @Test
    fun constructorCopyAndMergeKeepIndependentParameterFilters() {
        val scope = HandlerFixtures.Target::class.resolve()
        val original = ConstructorCondition<HandlerFixtures.Target>().parameters { it == listOf(String::class.java) }
        val copy = original.copy()
        copy mergeWith ConstructorCondition<HandlerFixtures.Target>().parameters { it.isEmpty() }

        val created = scope.constructor(copy).single().create()
        val named = scope.constructor(original).single().create("named")

        assertEquals("hi created", scope.firstMethod { name = "greet" }.of(created).invoke<String>("hi "))
        assertEquals("hi named", scope.firstMethod { name = "greet" }.of(named).invoke<String>("hi "))
    }

    @Test
    fun javaCopyOfBoundConditionCanResolveAnotherInstance() {
        val first = ResolverFixtures().apply { number = 7 }
        val second = ResolverFixtures().apply { number = 19 }
        val configuration = MemberCondition.Configuration(ResolverFixtures::class.java, memberInstance = first)
        val copy = ConditionReuseFixtures.JavaConditions.copiedNumberCondition(configuration)
        val secondConfiguration = MemberCondition.Configuration(ResolverFixtures::class.java, memberInstance = second)

        val field = copy.build(secondConfiguration).single()
        assertEquals(19, field.get<Int>())
        field.set(23)

        assertEquals(7, first.number)
        assertEquals(23, second.number)
    }

    @Test
    fun copyKeepsConditions() {
        assertEquals(listOf("staticValue"), names(staticOnly().copy()))
        assertEquals(listOf("throwing"), names(throwingOnly().copy()))
    }

    @Test
    fun mergedCopyReplacesOnlySuppliedPredicates() {
        val original = MethodCondition<ConditionReuseFixtures>().exceptionTypes { it.isEmpty() }
        val copy = original.copy()
        copy mergeWith MethodCondition<ConditionReuseFixtures>().name { it != "staticValue" }
        assertEquals(listOf("instanceValue"), names(copy.copy()))

        copy mergeWith MethodCondition<ConditionReuseFixtures>().exceptionTypes { Exception::class.java in it }
        assertEquals(listOf("throwing"), names(copy))
        assertEquals(listOf("instanceValue", "staticValue"), names(original).sorted())
    }

    @Test
    fun mergeWithKeepsConditions() {
        assertEquals(listOf("staticValue"), names(MethodCondition<ConditionReuseFixtures>().also { it mergeWith staticOnly() }))
        assertEquals(listOf("throwing"), names(MethodCondition<ConditionReuseFixtures>().also { it mergeWith throwingOnly() }))
    }
}