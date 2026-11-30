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
 * This file is created by fankes on 2026/12/1.
 */
package com.highcapable.kavaref.extension

import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.AbstractList

class JavaClassTest {

    private class StringList : ArrayList<String>()

    private inline fun <reified T> capturedClass() = T::class.java

    /** Nullable type arguments retain assignability across Class and KClass operands. */
    @Test
    fun nullableTypeArgumentsSupportInheritanceQueries() {
        val type = capturedClass<String?>()
        val kotlinType = String::class

        assertTrue(type isSubclassOf CharSequence::class.java)
        assertTrue(type isSubclassOf CharSequence::class)
        assertTrue(type isSubclassOf type)
        assertFalse(type isSubclassOf Number::class.java)
        assertFalse(type isNotSubclassOf CharSequence::class)
        assertTrue(type isNotSubclassOf Number::class.java)
        assertTrue(type isNotSubclassOf Number::class)
        assertTrue(kotlinType isSubclassOf CharSequence::class)
        assertTrue(kotlinType isSubclassOf capturedClass<CharSequence?>())
        assertFalse(kotlinType isNotSubclassOf capturedClass<CharSequence?>())
        assertTrue(kotlinType isNotSubclassOf Number::class)
    }

    /** Hierarchy queries distinguish ordinary parents, Object, interfaces and primitives. */
    @Test
    fun nullableTypeArgumentsSupportHierarchyQueries() {
        val list = capturedClass<ArrayList<String>?>()
        val string = capturedClass<String?>()
        val root = capturedClass<Any?>()
        val contract = capturedClass<CharSequence?>()
        val primitive = Int::class.java

        assertTrue(list.hasSuperclass)
        assertTrue(list.hasInterfaces)
        assertFalse(string.hasSuperclass)
        assertTrue(string.hasInterfaces)
        assertFalse(root.hasSuperclass)
        assertFalse(root.hasInterfaces)
        assertFalse(contract.hasSuperclass)
        assertFalse(contract.hasInterfaces)
        assertFalse(primitive.hasSuperclass)
        assertFalse(primitive.hasInterfaces)
        assertTrue(ArrayList::class.hasSuperclass)
        assertTrue(String::class.hasInterfaces)
        assertFalse(Any::class.hasSuperclass)
        assertFalse(CharSequence::class.hasInterfaces)
    }

    /** Modifier queries describe the class even when its type argument is nullable. */
    @Test
    fun nullableTypeArgumentsSupportModifierQueries() {
        val string = capturedClass<String?>()
        val abstract = capturedClass<AbstractList<String>?>()

        assertTrue(string.isPublic)
        assertTrue(string.isFinal)
        assertFalse(string.isPrivate)
        assertFalse(string.isProtected)
        assertFalse(string.isStatic)
        assertFalse(string.isAbstract)
        assertTrue(abstract.isAbstract)
        assertFalse(abstract.isFinal)
    }

    /** Generic superclass queries retain arguments and return empty arrays for non-generic parents. */
    @Test
    fun nullableTypeArgumentsSupportGenericSuperclassQueries() {
        val list = capturedClass<StringList?>()
        val string = capturedClass<String?>()
        val root = capturedClass<Any?>()
        val contract = capturedClass<CharSequence?>()

        assertSame(String::class.java, list.genericSuperclassTypeArguments().single())
        assertSame(String::class.java, StringList::class.genericSuperclassTypeArguments().single())
        assertTrue(string.genericSuperclassTypeArguments().isEmpty())
        assertTrue(root.genericSuperclassTypeArguments().isEmpty())
        assertTrue(contract.genericSuperclassTypeArguments().isEmpty())
        assertTrue(Int::class.java.genericSuperclassTypeArguments().isEmpty())
        assertTrue(String::class.genericSuperclassTypeArguments().isEmpty())
    }
}