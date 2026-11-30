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

import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type

class JavaTypeTest {

    private fun <T : Type> parameterized(type: T) = type.asParameterizedType()
    private fun <T : Type> parameterizedOrNull(type: T) = type.asParameterizedTypeOrNull()

    /** Ordinary generic callers retain the captured parameterized type and its arguments. */
    @Test
    fun genericCallersPreserveParameterizedType() {
        val type = typeRef<MutableList<String>>().type

        val required = parameterized(type)
        val optional = parameterizedOrNull(type)

        assertSame(type, required)
        assertSame(type, optional)
        assertSame(List::class.java, required.rawType)
        assertSame(String::class.java, required.actualTypeArguments.single())
    }

    /** Required conversion rejects classes, generic arrays, variables and wildcards. */
    @Test
    fun requiredConversionRejectsOtherTypes() {
        val clazz = String::class.java
        val array = typeRef<Array<List<String>>>().type
        val variable = List::class.java.typeParameters.single()
        val wildcard = (typeRef<List<String>>().type as ParameterizedType).actualTypeArguments.single()

        assertThrows(ClassCastException::class.java) { parameterized(clazz) }
        assertThrows(ClassCastException::class.java) { parameterized(array) }
        assertThrows(ClassCastException::class.java) { parameterized(variable) }
        assertThrows(ClassCastException::class.java) { parameterized(wildcard) }
    }

    /** Optional conversion returns null for non-parameterized reflection types. */
    @Test
    fun optionalConversionRejectsOtherTypes() {
        val clazz = String::class.java
        val array = typeRef<Array<List<String>>>().type
        val variable = List::class.java.typeParameters.single()
        val wildcard = (typeRef<List<String>>().type as ParameterizedType).actualTypeArguments.single()

        assertNull(parameterizedOrNull(clazz))
        assertNull(parameterizedOrNull(array))
        assertNull(parameterizedOrNull(variable))
        assertNull(parameterizedOrNull(wildcard))
    }

    /** Conversion preserves custom parameterized types without reading their contents. */
    @Test
    fun customParameterizedTypeIsNotInspected() {
        val type = object : ParameterizedType {
            override fun getRawType(): Type = error("raw type unavailable")
            override fun getActualTypeArguments(): Array<Type> = error("arguments unavailable")
            override fun getOwnerType(): Type = error("owner unavailable")
        }

        val required = parameterized(type)
        val optional = parameterizedOrNull(type)

        assertSame(type, required)
        assertSame(type, optional)
    }
}