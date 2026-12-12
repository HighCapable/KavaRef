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
 * This file is created by fankes on 2026/10/6.
 */
package com.highcapable.kavaref.demo.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.FieldCondition
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.condition.base.MemberCondition.Configuration.Companion.createConfiguration
import com.highcapable.kavaref.condition.extension.mergeWith
import com.highcapable.kavaref.resolver.processor.MemberProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Superclass and interface lookups respect condition scope, search precedence, and configuration.
 */
@RunWith(AndroidJUnit4::class)
class SuperclassInstrumentedTest {

    private val child = SuperclassFixtures.Child()

    private fun findOnChild(name: String) =
        SuperclassFixtures.Child::class.resolve().firstMethod { this.name = name; superclass(interfaces = true) }.of(child)

    @Test
    fun superclassDoesNotAffectOtherFiltersInSameScope() {
        val scope = SuperclassFixtures.Child::class.resolve().optional(silent = true)
        assertEquals(1, scope.method { name = "onlyInParent"; superclass() }.size)
        assertEquals(0, scope.method { name = "onlyInParent" }.size)
        assertEquals(0, scope.field { name = "parentField" }.size)
    }

    @Test
    fun superclassWorksOnStandaloneConditionAndItsCopy() {
        val condition = MethodCondition<SuperclassFixtures.Child>().name("onlyInParent").superclass()
        assertEquals(1, SuperclassFixtures.Child::class.resolve().method(condition).size)
        assertEquals(1, SuperclassFixtures.Child::class.resolve().method(condition.copy()).size)
    }

    @Test
    fun superclassReachesObject() {
        assertEquals(Any::class.java, SuperclassFixtures.Child::class.resolve().firstMethod { name = "hashCode"; superclass() }.self.declaringClass)
    }

    @Test
    fun objectMembersAreFoundFromObject() {
        assertEquals(Any::class.java, Any::class.resolve().firstMethod { name = "toString" }.self.declaringClass)
    }

    @Test
    fun interfaceDefaultMethodIsFound() {
        assertEquals("apiDefault", findOnChild("apiDefault").invoke())
        assertEquals("baseDefault", findOnChild("baseDefault").invoke())
    }

    @Test
    fun subInterfaceIsSearchedBeforeSuperInterface() {
        assertEquals("api", findOnChild("overridden").invoke())
    }

    @Test
    fun superclassIsSearchedBeforeInterfaces() {
        val resolver = findOnChild("parentValue")
        assertEquals(SuperclassFixtures.Parent::class.java, resolver.self.declaringClass)
        assertEquals("parent", resolver.invoke())
    }

    @Test
    fun interfaceConstantIsFound() {
        val field = SuperclassFixtures.Child::class.resolve().firstField { name = "BASE_CONSTANT"; superclass(interfaces = true) }
        assertEquals("base", field.get())
    }

    @Test
    fun superInterfaceIsSearchedFromInterface() {
        val resolver = SuperclassFixtures.Api::class.resolve().firstMethod { name = "baseDefault"; superclass(interfaces = true) }
        assertEquals("baseDefault", resolver.of(child).invoke())
    }

    @Test
    fun configurationIncludesInterfaces() {
        val configuration = SuperclassFixtures.Child::class.java.createConfiguration(
            memberInstance = child,
            superclass = MemberCondition.Configuration.Superclass.INCLUDE_INTERFACES
        )
        val resolvers = MethodCondition<SuperclassFixtures.Child>().name("apiDefault").build(configuration)
        assertEquals("apiDefault", resolvers.single().invoke())
    }

    @Test
    fun superclassModeKeepsTheWidest() {
        val condition = MethodCondition<SuperclassFixtures.Child>().name("apiDefault").superclass(interfaces = true).superclass()
        assertEquals(1, SuperclassFixtures.Child::class.resolve().method(condition).size)
    }

    @Test
    fun superclassFilterIsLocalAndIncludesTheStartingClass() {
        val scope = SuperclassFixtures.Parent::class.resolve().optional(silent = true)
        val methods = scope.method { name = "onlyInParent"; superclass { false } }
        val fields = scope.field { name = "parentField"; superclass { false } }

        assertTrue(methods.isEmpty())
        assertTrue(fields.isEmpty())
        assertEquals("onlyInParent", scope.firstMethod { name = "onlyInParent" }.self.name)
        assertEquals(1, scope.firstField { name = "parentField" }.of(child).get())
    }

    @Test
    fun interfacesAreOptInForEachFilteredCondition() {
        val scope = SuperclassFixtures.Child::class.resolve().optional(silent = true)
        val withInterfaces = scope.field { name = "BASE_CONSTANT"; superclass(interfaces = true) { it.isInterface } }
        val withoutInterfaces = scope.field { name = "BASE_CONSTANT"; superclass { it.isInterface } }

        assertEquals("base", withInterfaces.single().get())
        assertTrue(withoutInterfaces.isEmpty())
    }

    @Test
    fun onlyAcceptedClassesAreEnumeratedUpToTheFirstMatchingLevel() {
        val methodLookups = mutableListOf<Class<*>>()
        val fieldLookups = mutableListOf<Class<*>>()
        val scope = SuperclassFixtures.Child::class.resolve().processor(object : MemberProcessor.Resolver() {
            override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>) =
                super.getDeclaredMethods(declaringClass).also { methodLookups += declaringClass }

            override fun <T : Any> getDeclaredFields(declaringClass: Class<T>) =
                super.getDeclaredFields(declaringClass).also { fieldLookups += declaringClass }
        })
        val parent = SuperclassFixtures.Parent::class.java
        val methods = scope.method {
            name { it == "parentValue" || it == "onlyInParent" }
            superclass(interfaces = true) { it == parent || it.isInterface }
        }
        val fields = scope.field {
            name = "BASE_CONSTANT"
            superclass(interfaces = true) { it == parent || it == SuperclassFixtures.BaseApi::class.java }
        }

        assertEquals(listOf(parent), methodLookups)
        assertEquals(listOf("onlyInParent", "parentValue"), methods.map { it.self.name }.sorted())
        assertEquals(listOf(parent, SuperclassFixtures.BaseApi::class.java), fieldLookups)
        assertEquals("base", fields.single().get())
    }

    @Test
    fun lookupStopsAtTheFirstMatchingLayerAfterADeclaredMiss() {
        val methodLookups = mutableListOf<Class<*>>()
        val fieldLookups = mutableListOf<Class<*>>()
        val scope = SuperclassFixtures.Child::class.resolve().processor(object : MemberProcessor.Resolver() {
            override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>) =
                super.getDeclaredMethods(declaringClass).also { methodLookups += declaringClass }

            override fun <T : Any> getDeclaredFields(declaringClass: Class<T>) =
                super.getDeclaredFields(declaringClass).also { fieldLookups += declaringClass }
        })

        val methods = scope.method {
            name { it == "parentValue" || it == "onlyInParent" }
            superclass(interfaces = true)
        }
        val fields = scope.field {
            name { it == "parentField" || it == "BASE_CONSTANT" }
            superclass(interfaces = true)
        }

        assertEquals(listOf(SuperclassFixtures.Child::class.java, SuperclassFixtures.Parent::class.java), methodLookups)
        assertEquals(listOf(SuperclassFixtures.Child::class.java, SuperclassFixtures.Parent::class.java), fieldLookups)
        assertEquals(listOf("onlyInParent", "parentValue"), methods.map { it.self.name }.sorted())
        assertEquals(listOf("parentField"), fields.map { it.self.name })
    }

    @Test
    fun configuredInterfaceSearchKeepsClassAndInterfaceOrderWithALocalFilter() {
        val configuration = SuperclassFixtures.Child::class.java.createConfiguration(
            superclass = MemberCondition.Configuration.Superclass.INCLUDE_INTERFACES
        )
        val candidates = mutableListOf<Class<*>>()
        val methods = MethodCondition<SuperclassFixtures.Child>().name("overridden").superclass {
            candidates += it
            it.isInterface
        }.build(configuration)

        assertEquals(
            listOf(SuperclassFixtures.Child::class.java, SuperclassFixtures.Parent::class.java, Any::class.java, SuperclassFixtures.Api::class.java),
            candidates
        )
        assertEquals(SuperclassFixtures.Api::class.java, methods.single().self.declaringClass)
    }

    @Test
    fun lastSuperclassFilterReplacesEarlierFilterAndSurvivesUnfilteredCalls() {
        val scope = SuperclassFixtures.Child::class.resolve()
        val fields = scope.field {
            name { it == "parentField" || it == "BASE_CONSTANT" }
            superclass(interfaces = true) { it == SuperclassFixtures.Parent::class.java }
            superclass { it == SuperclassFixtures.BaseApi::class.java }
            superclass()
            superclass(interfaces = false)
        }

        assertEquals("base", fields.single().get())
    }

    @Test
    fun copiedConditionKeepsItsOwnSuperclassFilter() {
        val scope = SuperclassFixtures.Child::class.resolve()
        val original = MethodCondition<SuperclassFixtures.Child>().name("parentValue").superclass(interfaces = true) { it.isInterface }
        val copy = original.copy()
        original.superclass { it == SuperclassFixtures.Parent::class.java }

        assertEquals(SuperclassFixtures.Api::class.java, scope.method(copy).single().self.declaringClass)
        assertEquals(SuperclassFixtures.Parent::class.java, scope.method(original).single().self.declaringClass)
    }

    @Test
    fun mergeUsesIncomingSuperclassFilterOnlyWhenPresent() {
        val condition = FieldCondition<SuperclassFixtures.Child>().superclass(interfaces = true) { it == SuperclassFixtures.Parent::class.java }
        condition mergeWith FieldCondition<SuperclassFixtures.Child>().superclass { it.isInterface }
        condition mergeWith FieldCondition<SuperclassFixtures.Child>().name { it == "parentField" || it == "BASE_CONSTANT" }

        val fields = SuperclassFixtures.Child::class.resolve().field(condition)
        assertEquals("base", fields.single().get())
    }

    @Test
    fun throwingSuperclassFilterSkipsOnlyThatCandidateAndReportsItOnAMiss() {
        val scope = SuperclassFixtures.Child::class.resolve()
        val parent = SuperclassFixtures.Parent::class.java
        val filter: (Class<*>) -> Boolean = {
            if (it == parent) error("parent filter failed")
            it.isInterface
        }
        val methods = scope.method { name = "parentValue"; superclass(interfaces = true, filter = filter) }
        val exception = assertThrows(NoSuchFieldException::class.java) {
            scope.field { name = "parentField"; superclass(interfaces = true, filter = filter) }
        }

        assertEquals(SuperclassFixtures.Api::class.java, methods.single().self.declaringClass)
        val message = exception.message.orEmpty()
        val failures = message.substringAfter("[superclassFilter]", "")
        assertTrue(message, failures.contains(parent.name))
        assertTrue(message, failures.contains("IllegalStateException: parent filter failed"))
    }

    @Test
    fun notFoundMessageMentionsInterfaces() {
        val exception = assertThrows(NoSuchMethodException::class.java) {
            SuperclassFixtures.Child::class.resolve().method { name = "missing"; superclass(interfaces = true) }
        }
        val message = exception.message.orEmpty()
        assertTrue(message, message.contains("(Also tried in superclasses and interfaces)"))
    }
}