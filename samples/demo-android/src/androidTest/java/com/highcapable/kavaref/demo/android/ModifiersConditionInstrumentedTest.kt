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
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Member

@RunWith(AndroidJUnit4::class)
class ModifiersConditionInstrumentedTest {

    /** A public modifier condition matches a public varargs method. */
    @Test
    fun modifiersMatchDeclaredModifiers() {
        val methods = ModifiersConditionFixtures::class.resolve().method { name = "varargs"; modifiers(Modifiers.PUBLIC) }
        assertEquals(1, methods.size)
    }

    /** Varargs methods do not match transient conditions. */
    @Test
    fun transientDoesNotMatchVarargsMethods() {
        val resolver = ModifiersConditionFixtures::class.resolve()
        assertEquals(0, resolver.optional(silent = true).method { modifiers(Modifiers.TRANSIENT) }.size)
    }

    /** Bridge methods do not match volatile conditions. */
    @Test
    fun volatileDoesNotMatchBridgeMethods() {
        val resolver = ModifiersConditionFixtures.Sub::class.resolve()
        assertEquals(0, resolver.optional(silent = true).method { modifiers(Modifiers.VOLATILE) }.size)
    }

    /** Field-specific queries distinguish actual source modifiers from ordinary fields. */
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

    /** Method-specific queries report native, synchronized, static, final and abstract methods. */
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

    /** Visibility queries apply to fields, methods and constructors through Member. */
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

    /** Class queries retain meaningful nested type visibility, static, final and abstract flags. */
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