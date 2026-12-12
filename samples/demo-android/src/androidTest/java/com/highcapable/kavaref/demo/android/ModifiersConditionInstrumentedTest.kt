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
import androidx.test.filters.SdkSuppress
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.extension.isAbstract
import com.highcapable.kavaref.extension.isFinal
import com.highcapable.kavaref.extension.isNative
import com.highcapable.kavaref.extension.isPrivate
import com.highcapable.kavaref.extension.isProtected
import com.highcapable.kavaref.extension.isPublic
import com.highcapable.kavaref.extension.isStatic
import com.highcapable.kavaref.extension.isSynchronized
import com.highcapable.kavaref.extension.isTransient
import com.highcapable.kavaref.extension.isVolatile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Member

/**
 * Modifier conditions and queries distinguish flags on fields, methods, constructors, and classes.
 */
@RunWith(AndroidJUnit4::class)
class ModifiersConditionInstrumentedTest {

    @Test
    fun modifiersMatchDeclaredModifiers() {
        val methods = ModifiersConditionFixtures::class.resolve().method { name = "varargs"; modifiers(Modifiers.PUBLIC) }
        assertEquals(1, methods.size)
    }

    @Test
    fun transientDoesNotMatchVarargsMethods() {
        val resolver = ModifiersConditionFixtures::class.resolve()
        assertEquals(0, resolver.optional(silent = true).method { modifiers(Modifiers.TRANSIENT) }.size)
    }

    @Test
    fun volatileDoesNotMatchBridgeMethods() {
        val resolver = ModifiersConditionFixtures.Sub::class.resolve()
        assertEquals(0, resolver.optional(silent = true).method { modifiers(Modifiers.VOLATILE) }.size)
    }

    @Test
    @SdkSuppress(minSdkVersion = 24)
    fun defaultMethodConditionsDistinguishPlatformInterfaceMethods() {
        val comparator = Comparator::class.resolve()

        assertEquals(listOf("reversed"), comparator.method { name = "reversed"; isDefault = true }.map { it.self.name })
        assertEquals(listOf("compare"), comparator.method { name = "compare"; isDefaultNot = true }.map { it.self.name })
        assertTrue(comparator.optional(silent = true).method { name = "reversed"; isDefault = false }.isEmpty())
        assertTrue(comparator.optional(silent = true).method { name = "reversed"; isDefaultNot = true }.isEmpty())
    }

    @Test
    @SdkSuppress(maxSdkVersion = 23)
    fun defaultMethodConditionsReportApi24Requirement() {
        listOf(true, false).forEach { expected ->
            val comparator = Comparator::class.resolve()
            val failure = assertThrows(NoSuchMethodException::class.java) {
                comparator.method { name = "compare"; isDefault = expected }
            }
            val notFailure = assertThrows(NoSuchMethodException::class.java) {
                comparator.method { name = "compare"; isDefaultNot = expected }
            }

            listOf(failure, notFailure).forEach {
                val message = it.message.orEmpty()
                assertTrue(message, message.contains("java.lang.IllegalStateException: isDefault requires Android API 24 or later."))
            }
            assertTrue(comparator.optional(silent = true).method { name = "compare"; isDefault(expected) }.isEmpty())
            assertTrue(comparator.optional(silent = true).method { name = "compare"; isDefaultNot(expected) }.isEmpty())
        }
    }

    @Test
    fun fieldModifiersDescribeFields() {
        val fields = ModifiersConditionFixtures::class.java
        val constant = fields.getDeclaredField("CONSTANT")
        val changing = fields.getDeclaredField("changing")
        val temporary = fields.getDeclaredField("temporary")

        assertTrue(constant.isStatic)
        assertTrue(constant.isFinal)
        assertTrue(changing.isVolatile)
        assertFalse(changing.isTransient)
        assertTrue(temporary.isTransient)
        assertFalse(temporary.isVolatile)
        assertFalse(changing.isStatic)
        assertFalse(changing.isFinal)
    }

    @Test
    fun methodModifiersDescribeMethods() {
        val methods = ModifiersConditionFixtures::class.java
        val synchronized = methods.getDeclaredMethod("synchronizedValue")
        val native = methods.getDeclaredMethod("nativeValue")
        val fixed = methods.getDeclaredMethod("fixedValue")
        val abstract = ModifiersConditionFixtures.AbstractTarget::class.java.getDeclaredMethod("abstractValue")

        assertTrue(synchronized.isSynchronized)
        assertFalse(synchronized.isNative)
        assertTrue(native.isNative)
        assertFalse(native.isSynchronized)
        assertTrue(fixed.isStatic)
        assertTrue(fixed.isFinal)
        assertFalse(synchronized.isStatic)
        assertFalse(synchronized.isFinal)
        assertTrue(abstract.isAbstract)
        assertTrue(abstract.isProtected)
        assertFalse(synchronized.isAbstract)
    }

    @Test
    fun memberVisibilityDescribesMembers() {
        val method: Member = ModifiersConditionFixtures::class.java.getDeclaredMethod("varargs", Array<String>::class.java)
        val constructor: Member = ModifiersConditionFixtures::class.java.getDeclaredConstructor()
        val field: Member = ModifiersConditionFixtures::class.java.getDeclaredField("changing")

        assertTrue(method.isPublic)
        assertFalse(method.isPrivate)
        assertFalse(method.isProtected)
        assertTrue(constructor.isPublic)
        assertTrue(field.isPublic)
    }

    @Test
    fun classModifiersDescribeTypes() {
        val nested = ModifiersConditionFixtures.AbstractTarget::class.java

        assertTrue(nested.isPublic)
        assertTrue(nested.isStatic)
        assertTrue(nested.isAbstract)
        assertFalse(nested.isFinal)
        assertFalse(nested.isPrivate)
        assertFalse(nested.isProtected)
        assertTrue(String::class.java.isFinal)
    }
}