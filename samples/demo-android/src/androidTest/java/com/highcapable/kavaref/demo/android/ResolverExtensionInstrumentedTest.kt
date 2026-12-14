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
 * This file is created by fankes on 2026/12/2.
 */
package com.highcapable.kavaref.demo.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.highcapable.kavaref.resolver.ConstructorResolver
import com.highcapable.kavaref.resolver.FieldResolver
import com.highcapable.kavaref.resolver.MethodResolver
import com.highcapable.kavaref.resolver.extension.createResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * Native members can be wrapped for invocation, field access and construction without condition-based resolution.
 */
@RunWith(AndroidJUnit4::class)
class ResolverExtensionInstrumentedTest {

    @Test
    fun methodResolversBindIndependentlyAndCanBeCopied() {
        val method = HandlerFixtures.Target::class.java.getDeclaredMethod("greet", String::class.java)
        val first = method.createResolver().of(HandlerFixtures.Target("first"))
        val second = method.createResolver().of(HandlerFixtures.Target("second"))
        val copied = first.copy().of(HandlerFixtures.Target("copy"))

        assertSame(method, first.self)
        assertEquals("hi first", first.invoke<String>("hi "))
        assertEquals("hi second", second.invoke("hi "))
        assertEquals("hi copy", copied.invoke("hi "))
        assertThrows(IllegalStateException::class.java) { first.of(HandlerFixtures.Target("other")) }
        assertEquals("hi first", first.invoke("hi "))
    }

    @Test
    fun staticMethodDoesNotRequireAnInstance() {
        val method = ResolverFixtures::class.java.getDeclaredMethod("staticValue")
        val resolver = method.createResolver()

        assertEquals("static", resolver.invoke())
    }

    @Test
    fun fieldResolversReadAndWriteIndependentInstances() {
        val field = HandlerFixtures.Target::class.java.getDeclaredField("value")
        val first = field.createResolver().of(HandlerFixtures.Target("first"))
        val second = field.createResolver().of(HandlerFixtures.Target("second"))

        first.set("updated")

        assertSame(field, first.self)
        assertEquals("updated", first.get<String>())
        assertEquals("value", second.get())
    }

    @Test
    fun staticFieldDoesNotRequireAnInstance() {
        val field = HandlerFixtures.Target::class.java.getDeclaredField("staticValue")
        val resolver = field.createResolver()
        val original = resolver.get()

        try {
            resolver.set("updated")
            assertEquals("updated", resolver.get())
        } finally {
            resolver.set(original)
        }
    }

    @Test
    fun constructorResolverCreatesObjectsWithArguments() {
        val constructor = HandlerFixtures.Target::class.java.getDeclaredConstructor(String::class.java)
        val resolver = constructor.createResolver()

        val target = resolver.create("created")

        assertSame(constructor, resolver.self)
        val method = HandlerFixtures.Target::class.java.getDeclaredMethod("greet", String::class.java)
        assertEquals("hi created", method.createResolver().of(target).invoke("hi "))
    }

    @Test
    fun wrappingDoesNotOpenPrivateMembers() {
        val method = HandlerFixtures.Target::class.java.getDeclaredMethod("greet", String::class.java)
        val field = HandlerFixtures.Target::class.java.getDeclaredField("value")
        val target = HandlerFixtures.Target("target")

        val methodResolver = method.createResolver().of(target)
        val fieldResolver = field.createResolver().of(target)

        assertThrows(IllegalAccessException::class.java) { method.invoke(target, "hi ") }
        assertThrows(IllegalAccessException::class.java) { field.get(target) }
        assertEquals("hi target", methodResolver.invoke("hi "))
        assertEquals("value", fieldResolver.get())
    }

    @Test
    fun handlersReceiveTheOriginalMembers() {
        val originalMethod = HandlerFixtures.Target::class.java.getDeclaredMethod("greet", String::class.java)
        val originalField = HandlerFixtures.Target::class.java.getDeclaredField("value")
        val originalConstructor = HandlerFixtures.Target::class.java.getDeclaredConstructor(String::class.java)
        val methodResolver = originalMethod.createResolver().withHandler(object : MethodResolver.Handler() {
            override fun invoke(method: Method, instance: Any?, args: Array<out Any?>): Any? {
                assertSame(originalMethod, method)
                return super.invoke(method, instance, args)
            }
        })
        val fieldResolver = originalField.createResolver().withHandler(object : FieldResolver.Handler() {
            override fun get(field: Field, instance: Any?): Any? {
                assertSame(originalField, field)
                return super.get(field, instance)
            }
        })
        val constructorResolver = originalConstructor.createResolver().withHandler(object : ConstructorResolver.Handler() {
            override fun <T> newInstance(constructor: Constructor<T>, args: Array<out Any?>): T {
                assertSame(originalConstructor, constructor)
                return super.newInstance(constructor, args)
            }
        })

        val target = constructorResolver.create("handled")

        assertEquals("hi handled", methodResolver.of(target).invoke("hi "))
        assertEquals("value", fieldResolver.of(target).get())
    }

    @Test
    fun invalidArgumentsAndReceiversFollowStrictAndQuietContracts() {
        val method = ResolverFixtures::class.java.getDeclaredMethod("staticValue").createResolver()
        val field = HandlerFixtures.Target::class.java.getDeclaredField("value").createResolver().of(Any())
        val constructor = HandlerFixtures.Target::class.java.getDeclaredConstructor(String::class.java).createResolver()

        assertThrows(IllegalArgumentException::class.java) { method.invoke("unexpected") }
        assertNull(method.invokeQuietly("unexpected"))
        assertThrows(IllegalArgumentException::class.java) { field.get() }
        assertNull(field.getQuietly())
        assertThrows(IllegalArgumentException::class.java) { field.set("updated") }
        field.setQuietly("updated")
        assertThrows(IllegalArgumentException::class.java) { constructor.create(123) }
        assertNull(constructor.createQuietly(123))
    }
}