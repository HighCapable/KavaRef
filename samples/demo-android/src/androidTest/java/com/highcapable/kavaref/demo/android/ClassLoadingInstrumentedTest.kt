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

@RunWith(AndroidJUnit4::class)
class ClassLoadingInstrumentedTest {

    /** Loading a class by name does not initialize it by default. */
    @Test
    fun toClassDoesNotInitializeByDefault() {
        ClassLoadingFixtures.ToClassDefaultTarget::class.java.name.toClass()
        assertFalse(ClassLoadingFixtures.InitFlags.toClassDefaultInitialized)
    }

    /** Loading a class initializes it when explicitly requested. */
    @Test
    fun toClassInitializesWhenRequested() {
        ClassLoadingFixtures.ToClassExplicitTarget::class.java.name.toClass(initialize = true)
        assertTrue(ClassLoadingFixtures.InitFlags.toClassExplicitInitialized)
    }

    /** VariousClass skips missing candidates without an explicit class loader. */
    @Test
    fun variousClassLoadsWithoutLoader() {
        val name = ClassLoadingFixtures::class.java.name
        assertEquals(ClassLoadingFixtures::class.java, VariousClass("com.example.Missing", name).loadOrNull())
    }

    /** VariousClass loads classes without initializing them by default. */
    @Test
    fun variousClassDoesNotInitializeByDefault() {
        VariousClass(ClassLoadingFixtures.VariousClassTarget::class.java.name).load()
        assertFalse(ClassLoadingFixtures.InitFlags.variousClassInitialized)
    }

    /** Typed class loading accepts class type parameters and returns null for missing classes. */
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

    /** Typed lazy loading accepts class type parameters and returns null for missing classes. */
    @Test
    fun typedLazyClassWorksWithClassTypeParameters() {
        val loader = TypedLoader<CharSequence>()
        val matched by loader.lazy(String::class.java.name)
        val missing by loader.lazyOrNull("com.example.Missing")
        assertEquals(String::class.java, matched)
        assertNull(missing)
    }

    /** Nullable lazy loading attempts a missing class only once across repeated reads. */
    @Test
    fun nullableLazyClassLoadsMissingClassOnce() {
        val loader = CountingClassLoader()
        val missing by lazyClassOrNull("com.example.Missing", loader = { loader })
        repeat(5) { assertNull(missing) }
        assertEquals(1, loader.count.get())
    }

    /** Concurrent lazy reads load the class once and return the same class. */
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

    /** Initialization failures return null, including repeated and typed loads. */
    @Test
    fun variousClassReturnsNullWhenInitializationFails() {
        val target = ClassLoadingFixtures.FailingLoadTarget::class.java
        val candidates = VariousClass("com.example.Missing", target.name)

        assertEquals(target, candidates.loadOrNull(initialize = false))
        assertNull(candidates.loadOrNull(initialize = true))
        assertNull(candidates.loadOrNull<Any>(initialize = true))
    }

    /** Candidates with failed initializers are skipped and the selected fallback is initialized. */
    @Test
    fun variousClassInitializesFallbackAfterFailure() {
        val target = ClassLoadingFixtures.FallbackTarget::class.java
        val candidates = VariousClass(ClassLoadingFixtures.FailingFallbackTarget::class.java.name, target.name)

        assertEquals(target, candidates.loadOrNull(initialize = true))
        assertTrue(ClassLoadingFixtures.InitFlags.fallbackInitialized)
        assertEquals(target, candidates.load(initialize = true))
        assertEquals(target, candidates.loadOrNull<Any>(initialize = true))
    }

    /** Nullable lazy loading caches null when candidate initialization fails. */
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

    /** Nullable typed lazy loading initializes and caches a fallback after a failed candidate. */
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

    /** Empty or missing candidates return null and the non-null loading entry throws. */
    @Test
    fun variousClassHandlesNoLoadableCandidates() {
        val empty = VariousClass()
        val missing = VariousClass("com.example.Missing")

        assertNull(empty.loadOrNull(initialize = true))
        assertNull(missing.loadOrNull(initialize = true))
        assertThrows(NoClassDefFoundError::class.java) { empty.load(initialize = true) }
        assertThrows(NoClassDefFoundError::class.java) { missing.load(initialize = true) }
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