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
package com.highcapable.kavaref.demo

import com.highcapable.kavaref.KavaRef.Companion.asResolver
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.extension.ArrayClass
import com.highcapable.kavaref.extension.makeAccessible
import com.highcapable.kavaref.resolver.ConstructorResolver
import com.highcapable.kavaref.resolver.FieldResolver
import com.highcapable.kavaref.resolver.MethodResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Member
import java.math.BigDecimal
import kotlin.reflect.KClass

/**
 * Resolvers bind instances, support typed access and handle accessibility and array class boundaries.
 */
class ResolverTest {

    private val resolver = ResolverFixtures::class.resolve()

    @Test
    fun asResolverUsesReceiverAsInstance() {
        val clazz: Any = ResolverFixtures::class.java
        assertEquals("ResolverFixtures", clazz.asResolver().firstMethod { name = "getSimpleName"; emptyParameters() }.invoke())
        assertEquals("KavaRef", File("KavaRef").asResolver().firstMethod { name = "getName"; emptyParameters() }.invoke())
    }

    @Test
    fun instanceScopeBindsPrivateMembersWithoutMakingThemAccessibleDuringLookup() {
        val target = HandlerFixtures.Target("bound")
        val other = HandlerFixtures.Target("other")
        val scope = target.asResolver()

        val method = scope.method().name("greet").build().single()
        val field = scope.field { name = "value" }.single()
        val constructor = HandlerFixtures.Target::class.resolve().constructor { emptyParameters() }.single()

        assertThrows(IllegalAccessException::class.java) { method.self.invoke(target, "hi ") }
        assertThrows(IllegalAccessException::class.java) { field.self.get(target) }
        assertThrows(IllegalAccessException::class.java) { constructor.self.newInstance() }
        assertThrows(IllegalStateException::class.java) { method.of(other) }
        assertThrows(IllegalStateException::class.java) { field.of(other) }
        assertEquals("hi bound", method.invoke<String>("hi "))
        field.set("updated")
        assertEquals("updated", field.get<String>())
        assertEquals("value", other.asResolver().firstField { name = "value" }.get<String>())
        val created = constructor.create()
        assertEquals("hi created", created.asResolver().firstMethod { name = "greet" }.invoke<String>("hi "))
    }

    @Test
    fun starProjectedClassesBindInstancesAndCreateObjects() {
        val clazz: Class<*> = Class.forName(ResolverFixtures::class.java.name)
        val target: Any = ResolverFixtures()
        val scope = clazz.resolve()

        val method = scope.firstMethod { name = "privateValue" }.of(target)
        val field = scope.firstField { name = "number" }.of(target)
        val created = scope.firstConstructor { emptyParameters() }.create()

        assertEquals("private", method.invoke<String>())
        assertEquals(1, field.get<Int>())
        field.set(7)
        assertEquals(7, field.get<Int>())
        assertEquals(7, (target as ResolverFixtures).number)
        assertTrue(created is ResolverFixtures)
        assertEquals(1, (created as ResolverFixtures).number)
    }

    @Test
    fun starProjectedKClassesBindInstancesAndCreateObjects() {
        val clazz: KClass<*> = ResolverFixtures::class
        val target: Any = ResolverFixtures()
        val scope = clazz.resolve()

        val method = scope.firstMethod { name = "privateValue" }.of(target)
        val field = scope.firstField { name = "number" }.of(target)
        val created = scope.firstConstructor { emptyParameters() }.create()

        assertEquals("private", method.invoke<String>())
        assertEquals(1, field.get<Int>())
        field.set(19)
        assertEquals(19, field.get<Int>())
        assertEquals(19, (target as ResolverFixtures).number)
        assertTrue(created is ResolverFixtures)
        assertEquals(1, (created as ResolverFixtures).number)
    }

    @Test
    fun boundedProjectedClassesBindInstancesOfTheirUpperBound() {
        val clazz: Class<out Number> = BigDecimal::class.java
        val kClass: KClass<out Number> = BigDecimal::class
        val target: Number = BigDecimal("7")

        val method = clazz.resolve().firstMethod { name = "intValue"; emptyParameters() }.of(target)
        val kMethod = kClass.resolve().firstMethod { name = "intValue"; emptyParameters() }.of(target)

        assertEquals(7, method.invoke<Int>())
        assertEquals(7, kMethod.invoke<Int>())
    }

    @Test
    fun genericClassScopesBindConstructedInstances() {
        fun <T : Any> createAndRead(clazz: Class<T>): String? {
            val scope = clazz.resolve()
            val target = scope.firstConstructor { emptyParameters() }.create()
            return scope.firstMethod { name = "privateValue" }.of(target).invoke<String>()
        }

        val value = createAndRead(ResolverFixtures::class.java)
        val target: ResolverFixtures = ResolverFixtures::class.resolve().firstConstructor { emptyParameters() }.create()

        assertEquals("private", value)
        assertEquals(1, target.number)
    }

    @Test
    fun projectedClassMembersRejectIncompatibleReceiversDuringAccess() {
        val clazz: Class<*> = ResolverFixtures::class.java
        val kClass: KClass<*> = ResolverFixtures::class
        val target: Any = "wrong receiver"
        val method = clazz.resolve().firstMethod { name = "privateValue" }.of(target)
        val field = kClass.resolve().firstField { name = "number" }.of(target)

        assertThrows(IllegalArgumentException::class.java) { method.invoke() }
        assertThrows(IllegalArgumentException::class.java) { field.get() }
        assertThrows(IllegalArgumentException::class.java) { field.set(7) }
    }

    @Test
    fun makeAccessibleSucceedsRepeatedly() {
        val method = resolver.firstMethod { name = "privateValue" }.of(ResolverFixtures())
        assertTrue(method.self.makeAccessible { error("Unexpected access failure: $it") })
        assertTrue(method.self.makeAccessible())
        repeat(3) { assertEquals("private", method.invoke()) }
    }

    @Test
    fun unsupportedMemberReportsFailureWithoutCause() {
        val member = object : Member by ResolverFixtures::class.java.getDeclaredMethod("privateValue") {}
        val failures = mutableListOf<Throwable?>()

        val accessible = member.makeAccessible { failures += it }

        assertEquals(false, accessible)
        assertEquals(listOf<Throwable?>(null), failures)
    }

    @Test
    fun typedInvokeAndGetWorkWithClassTypeParameters() {
        val method = resolver.firstMethod { name = "staticValue" }
        val field = resolver.firstField { name = "number" }.of(ResolverFixtures())
        assertEquals("static", TypedAccessor<String>().invoke(method))
        assertEquals("static", TypedAccessor<String>().invokeQuietly(method))
        assertEquals(1, TypedAccessor<Int>().get(field))
        assertEquals(1, TypedAccessor<Int>().getQuietly(field))
        val constructor = resolver.firstConstructor { emptyParameters() }
        assertEquals(ResolverFixtures::class.java, TypedCreator<Any>().createAsType(constructor).javaClass)
        assertEquals(ResolverFixtures::class.java, TypedCreator<Any>().createAsTypeQuietly(constructor)?.javaClass)
    }

    @Test
    fun arrayClassMatchesRuntimeArrayClasses() {
        assertEquals(arrayOf("value").javaClass, ArrayClass(String::class.java))
        assertEquals(arrayOf("value").javaClass, ArrayClass(String::class))
        assertEquals(arrayOf("value").javaClass, ArrayClass("java.lang.String", String::class.java.classLoader))
        assertEquals(intArrayOf(1).javaClass, ArrayClass(Int::class.java))
        assertEquals(intArrayOf(1).javaClass, ArrayClass(Int::class))
        assertEquals(arrayOf(intArrayOf(1)).javaClass, ArrayClass(ArrayClass(Int::class)))
        assertEquals(arrayOf(arrayOf("value")).javaClass, ArrayClass("[Ljava.lang.String;"))
    }

    @Test
    fun arrayClassResolversBindArrayInstances() {
        val values = arrayOf("value")
        val numbers = intArrayOf(1)
        val nested = arrayOf(intArrayOf(1))
        val referenceResolver = ArrayClass(String::class).resolve().firstMethod {
            name = "equals"; parameters(Any::class); superclass()
        }.of(values)
        val primitiveResolver = ArrayClass(Int::class.java).resolve().firstMethod {
            name = "equals"; parameters(Any::class); superclass()
        }.of(numbers)
        val nestedResolver = ArrayClass(ArrayClass(Int::class)).resolve().firstMethod {
            name = "equals"; parameters(Any::class); superclass()
        }.of(nested)

        assertEquals(true, referenceResolver.invoke<Boolean>(values))
        assertEquals(false, referenceResolver.invoke<Boolean>(arrayOf("value")))
        assertEquals(true, primitiveResolver.invoke<Boolean>(numbers))
        assertEquals(false, primitiveResolver.invoke<Boolean>(intArrayOf(1)))
        assertEquals(true, nestedResolver.invoke<Boolean>(nested))
    }

    @Test
    fun arrayClassRejectsInvalidComponents() {
        assertThrows(IllegalArgumentException::class.java) { ArrayClass(Void.TYPE) }
        assertThrows(ClassNotFoundException::class.java) { ArrayClass("com.example.Missing") }
    }

    /** Calls the typed functions with a type parameter of the class, which cannot be reified. */
    private class TypedAccessor<T> {

        fun invoke(method: MethodResolver<*>) = method.invoke<T>()

        fun invokeQuietly(method: MethodResolver<*>) = method.invokeQuietly<T>()

        fun get(field: FieldResolver<*>) = field.get<T>()

        fun getQuietly(field: FieldResolver<*>) = field.getQuietly<T>()
    }

    /** Calls the typed functions of [ConstructorResolver] with a type parameter of the class, which cannot be reified. */
    private class TypedCreator<T> {

        fun createAsType(constructor: ConstructorResolver<*>) = constructor.createAsType<T>()

        fun createAsTypeQuietly(constructor: ConstructorResolver<*>) = constructor.createAsTypeQuietly<T>()
    }
}