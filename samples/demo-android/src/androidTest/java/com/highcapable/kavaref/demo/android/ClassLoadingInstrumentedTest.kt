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
import com.highcapable.kavaref.extension.VariousClass
import com.highcapable.kavaref.extension.lazyClass
import com.highcapable.kavaref.extension.lazyClassOrNull
import com.highcapable.kavaref.extension.toClass
import com.highcapable.kavaref.extension.toClassOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Type
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * Class loading supports initialization control, candidate fallback, typed access, and concurrent lazy reads.
 */
@RunWith(AndroidJUnit4::class)
class ClassLoadingInstrumentedTest {

    @Test
    fun toClassDoesNotInitializeByDefault() {
        ClassLoadingFixtures.ToClassDefaultTarget::class.java.name.toClass()
        assertFalse(ClassLoadingFixtures.InitFlags.toClassDefaultInitialized)
    }

    @Test
    fun toClassInitializesWhenRequested() {
        ClassLoadingFixtures.ToClassExplicitTarget::class.java.name.toClass(initialize = true)
        assertTrue(ClassLoadingFixtures.InitFlags.toClassExplicitInitialized)
    }

    @Test
    fun variousClassLoadsWithoutLoader() {
        val name = ClassLoadingFixtures::class.java.name
        assertEquals(ClassLoadingFixtures::class.java, VariousClass("com.example.Missing", name).loadOrNull())
    }

    @Test
    fun variousClassDoesNotInitializeByDefault() {
        VariousClass(ClassLoadingFixtures.VariousClassTarget::class.java.name).load()
        assertFalse(ClassLoadingFixtures.InitFlags.variousClassInitialized)
    }

    @Test
    fun typedClassLoadingWorksWithClassTypeParameters() {
        val name = String::class.java.name
        val loader = TypedLoader<CharSequence>()
        assertEquals(String::class.java, loader.toClass(name))
        assertEquals(String::class.java, loader.toClassOrNull(name))
        assertNull(loader.toClassOrNull("com.example.Missing"))
        assertEquals(String::class.java, loader.load(name))
        assertEquals(String::class.java, loader.loadOrNull(name))
        assertEquals(String::class.java, loader.typeToClass(String::class.java))
        assertEquals(String::class.java, loader.typeToClassOrNull(String::class.java))
    }

    @Test
    fun typedLazyClassWorksWithClassTypeParameters() {
        val loader = TypedLoader<CharSequence>()
        val matched by loader.lazy(String::class.java.name)
        val missing by loader.lazyOrNull("com.example.Missing")
        assertEquals(String::class.java, matched)
        assertNull(missing)
    }

    @Test
    fun nullableLazyClassLoadsMissingClassOnce() {
        val loader = CountingClassLoader()
        val missing by lazyClassOrNull("com.example.Missing", loader = { loader })
        repeat(5) { assertNull(missing) }
        assertEquals(1, loader.count.get())
    }

    @Test
    fun lazyClassLoadsOnceOnConcurrentAccess() {
        val loader = CountingClassLoader()
        val holder = object {
            val clazz by lazyClass(ClassLoadingFixtures::class.java.name, loader = { loader })
        }
        val start = CountDownLatch(1)
        val results = arrayOfNulls<Class<*>>(8)
        val threads = results.indices.map { index -> thread { start.await(); results[index] = holder.clazz } }
        start.countDown()
        threads.forEach { it.join() }
        assertEquals(1, loader.count.get())
        assertEquals(listOf(ClassLoadingFixtures::class.java), results.distinct())
    }

    @Test
    fun variousClassReturnsNullWhenInitializationFails() {
        val target = ClassLoadingFixtures.FailingLoadTarget::class.java
        val candidates = VariousClass("com.example.Missing", target.name)

        assertEquals(target, candidates.loadOrNull(initialize = false))
        assertThrows(NoClassDefFoundError::class.java) { candidates.load(initialize = true) }
        assertThrows(NoClassDefFoundError::class.java) { VariousClass(target.name, "com.example.Missing").load(initialize = true) }
        assertNull(candidates.loadOrNull(initialize = true))
        assertNull(candidates.loadOrNull<Any>(initialize = true))
    }

    @Test
    fun variousClassInitializesFallbackAfterFailure() {
        val target = ClassLoadingFixtures.FallbackTarget::class.java
        val candidates = VariousClass(ClassLoadingFixtures.FailingFallbackTarget::class.java.name, target.name)

        assertEquals(target, candidates.loadOrNull(initialize = true))
        assertTrue(ClassLoadingFixtures.InitFlags.fallbackInitialized)
        assertEquals(target, candidates.load(initialize = true))
        assertEquals(target, candidates.loadOrNull<Any>(initialize = true))
    }

    @Test
    fun nullableLazyClassCachesInitializationFailure() {
        val candidates = VariousClass(ClassLoadingFixtures.FailingLazyTarget::class.java.name)
        var loaderRequests = 0
        val missing by lazyClassOrNull(candidates, initialize = true, loader = {
            loaderRequests++
            ClassLoadingFixtures::class.java.classLoader
        })

        repeat(3) { assertNull(missing) }
        assertEquals(1, loaderRequests)
    }

    @Test
    fun nullableLazyClassCachesInitializedFallback() {
        val target = ClassLoadingFixtures.LazyFallbackTarget::class.java
        val candidates = VariousClass(ClassLoadingFixtures.FailingLazyFallbackTarget::class.java.name, target.name)
        var loaderRequests = 0
        val matched by lazyClassOrNull<Any>(candidates, initialize = true, loader = {
            loaderRequests++
            ClassLoadingFixtures::class.java.classLoader
        })

        repeat(3) { assertEquals(target, matched) }
        assertTrue(ClassLoadingFixtures.InitFlags.lazyFallbackInitialized)
        assertEquals(1, loaderRequests)
    }

    @Test
    fun variousClassHandlesNoLoadableCandidates() {
        val empty = VariousClass()
        val missing = VariousClass("com.example.Missing", "com.example.AlsoMissing")
        val lazyMissing by lazyClass(missing)

        assertNull(empty.loadOrNull(initialize = true))
        assertNull(missing.loadOrNull(initialize = true))
        assertThrows(NoClassDefFoundError::class.java) { empty.load(initialize = true) }
        val failure = assertThrows(ClassNotFoundException::class.java) { missing.load(initialize = true) }
        assertEquals("Failed to match any class of VariousClass [com.example.Missing, com.example.AlsoMissing]", failure.message)
        assertThrows(ClassNotFoundException::class.java) { missing.load<Any>() }
        assertThrows(ClassNotFoundException::class.java) { lazyMissing }
    }

    /** A [ClassLoader] that counts the loading attempts, each attempt takes a while to expose concurrent loading. */
    private class CountingClassLoader : ClassLoader(ClassLoadingInstrumentedTest::class.java.classLoader) {

        val count = AtomicInteger()

        override fun loadClass(name: String, resolve: Boolean): Class<*> {
            count.incrementAndGet()
            Thread.sleep(10)
            return super.loadClass(name, resolve)
        }
    }

    /** Calls the typed functions with a type parameter of the class, which cannot be reified. */
    private class TypedLoader<T : Any> {

        fun toClass(name: String) = name.toClass<T>()

        fun toClassOrNull(name: String) = name.toClassOrNull<T>()

        fun load(name: String) = VariousClass(name).load<T>()

        fun loadOrNull(name: String) = VariousClass(name).loadOrNull<T>()

        fun typeToClass(type: Type) = type.toClass<T>()

        fun typeToClassOrNull(type: Type) = type.toClassOrNull<T>()

        fun lazy(name: String) = lazyClass<T>(name)

        fun lazyOrNull(name: String) = lazyClassOrNull<T>(name)
    }
}