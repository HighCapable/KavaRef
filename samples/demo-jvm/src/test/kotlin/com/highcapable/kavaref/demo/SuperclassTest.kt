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

package com.highcapable.kavaref.demo

import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.condition.base.MemberCondition.Configuration.Companion.createConfiguration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperclassTest {

    private val child = SuperclassFixtures.Child()

    private fun findOnChild(name: String) =
        SuperclassFixtures.Child::class.resolve().firstMethod { this.name = name; superclass(interfaces = true) }.of(child)

    /** A condition inheritance search does not affect other lookups in the same scope. */
    @Test
    fun superclassDoesNotAffectOtherFiltersInSameScope() {
        val scope = SuperclassFixtures.Child::class.resolve().optional(silent = true)
        assertEquals(1, scope.method { name = "onlyInParent"; superclass() }.size)
        assertEquals(0, scope.method { name = "onlyInParent" }.size)
        assertEquals(0, scope.field { name = "parentField" }.size)
    }

    /** Standalone conditions and their copies retain inheritance search settings. */
    @Test
    fun superclassWorksOnStandaloneConditionAndItsCopy() {
        val condition = MethodCondition<SuperclassFixtures.Child>().name("onlyInParent").superclass()
        assertEquals(1, SuperclassFixtures.Child::class.resolve().method(condition).size)
        assertEquals(1, SuperclassFixtures.Child::class.resolve().method(condition.copy()).size)
    }

    /** Superclass search includes members declared by Object. */
    @Test
    fun superclassReachesObject() {
        assertEquals(Any::class.java, SuperclassFixtures.Child::class.resolve().firstMethod { name = "hashCode"; superclass() }.self.declaringClass)
    }

    /** Object members can be resolved directly from Object. */
    @Test
    fun objectMembersAreFoundFromObject() {
        assertEquals(Any::class.java, Any::class.resolve().firstMethod { name = "toString" }.self.declaringClass)
    }

    /** Inheritance search resolves default methods from interfaces and superinterfaces. */
    @Test
    fun interfaceDefaultMethodIsFound() {
        assertEquals("apiDefault", findOnChild("apiDefault").invoke())
        assertEquals("baseDefault", findOnChild("baseDefault").invoke())
    }

    /** Subinterface methods take precedence over matching superinterface methods. */
    @Test
    fun subInterfaceIsSearchedBeforeSuperInterface() {
        assertEquals("api", findOnChild("overridden").invoke())
    }

    /** Superclass members take precedence over matching interface members. */
    @Test
    fun superclassIsSearchedBeforeInterfaces() {
        val resolver = findOnChild("parentValue")
        assertEquals(SuperclassFixtures.Parent::class.java, resolver.self.declaringClass)
        assertEquals("parent", resolver.invoke())
    }

    /** Interface search resolves static interface methods. */
    @Test
    fun interfaceStaticMethodIsFound() {
        assertEquals("apiStatic", findOnChild("apiStatic").invoke())
    }

    /** Interface search resolves constants inherited from superinterfaces. */
    @Test
    fun interfaceConstantIsFound() {
        val field = SuperclassFixtures.Child::class.resolve().firstField { name = "BASE_CONSTANT"; superclass(interfaces = true) }
        assertEquals("base", field.get())
    }

    /** Interface resolution can search and invoke a superinterface default method. */
    @Test
    fun superInterfaceIsSearchedFromInterface() {
        val resolver = SuperclassFixtures.Api::class.resolve().firstMethod { name = "baseDefault"; superclass(interfaces = true) }
        assertEquals("baseDefault", resolver.of(child).invoke())
    }

    /** Configuration-level inheritance settings include interface methods. */
    @Test
    fun configurationIncludesInterfaces() {
        val configuration = SuperclassFixtures.Child::class.java.createConfiguration(
            memberInstance = child,
            superclass = MemberCondition.Configuration.Superclass.INCLUDE_INTERFACES
        )
        val resolvers = MethodCondition<SuperclassFixtures.Child>().name("apiDefault").build(configuration)
        assertEquals("apiDefault", resolvers.single().invoke())
    }

    /** Repeated inheritance settings preserve interface search when it is already enabled. */
    @Test
    fun superclassModeKeepsTheWidest() {
        val condition = MethodCondition<SuperclassFixtures.Child>().name("apiDefault").superclass(interfaces = true).superclass()
        assertEquals(1, SuperclassFixtures.Child::class.resolve().method(condition).size)
    }

    /** Lookup failure messages identify searches through superclasses and interfaces. */
    @Test
    fun notFoundMessageMentionsInterfaces() {
        val exception = assertThrows(NoSuchMethodException::class.java) {
            SuperclassFixtures.Child::class.resolve().method { name = "missing"; superclass(interfaces = true) }
        }
        val message = exception.message.orEmpty()
        assertTrue(message, message.contains("(Also tried in superclasses and interfaces)"))
    }
}