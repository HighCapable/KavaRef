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
import androidx.test.platform.app.InstrumentationRegistry
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.matcher.WildcardTypeMatcher
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.parameterizedBy
import com.highcapable.kavaref.condition.matcher.extension.toTypeMatcher
import com.highcapable.kavaref.condition.type.VagueType
import com.highcapable.kavaref.extension.ArrayClass
import com.highcapable.kavaref.extension.ClassLoaderProvider
import com.highcapable.kavaref.extension.toClass
import dalvik.system.PathClassLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable

@RunWith(AndroidJUnit4::class)
class TypeConditionInstrumentedTest {

    private val resolver = TypeConditionFixtures::class.resolve()

    private fun wildcardMethods(matcher: WildcardTypeMatcher) =
        resolver.method { genericParameters(List::class.parameterizedBy(matcher)) }.map { it.self.name }.sorted()

    /** Class names match parameter types in positive and negative conditions. */
    @Test
    fun stringTypesMatchParameters() {
        assertEquals(listOf("named"), resolver.method { parameters("java.lang.String", "java.lang.String") }.map { it.self.name })
        assertEquals(listOf("mixed"), resolver.method { parameterCount = 2; parametersNot("java.lang.String", "java.lang.String") }.map { it.self.name })
    }

    /** A missing parameter class does not match a negative optional condition. */
    @Test
    fun unresolvedStringTypeIsNotMatchedInOptionalMode() {
        assertEquals(0, resolver.optional(silent = true).method { name = "plain"; parametersNot("com.example.Missing") }.size)
    }

    /** A missing parameter class throws during a normal lookup. */
    @Test
    fun unresolvedStringTypeThrowsInNormalMode() {
        assertThrows(ClassNotFoundException::class.java) {
            resolver.method { name = "plain"; parameters("com.example.Missing") }
        }
    }

    /** Missing class names are validated even when another part of the condition cannot match. */
    @Test
    fun unresolvedStringTypesThrowAcrossShortCircuitBoundaries() {
        val conditions = listOf<MethodCondition<TypeConditionFixtures>.() -> Unit>(
            { name = "plain"; parameters(String::class, "com.example.Missing") },
            { name = "mixed"; parameters(Int::class, "com.example.Missing") },
            { name = "plain"; parametersNot(String::class, "com.example.Missing") },
            { name = "exceptions"; exceptionTypes("com.example.Missing") },
            { name = "exceptions"; exceptionTypes(String::class, "com.example.Missing") },
            { name = "exceptions"; exceptionTypesNot("com.example.Missing") },
            { name = "absent"; parameters("com.example.Missing") },
            { name = "plain"; parameters { false }; returnType("com.example.Missing") }
        )

        conditions.forEach { condition ->
            assertThrows(ClassNotFoundException::class.java) { resolver.method(condition) }
        }
        assertThrows(ClassNotFoundException::class.java) {
            Runnable::class.resolve().constructor { parameters("com.example.Missing") }
        }
        assertThrows(ClassNotFoundException::class.java) {
            Any::class.resolve().field { type("com.example.Missing") }
        }
    }

    /** Missing class names make both positive and negative optional conditions fail closed. */
    @Test
    fun unresolvedStringTypesDoNotMatchAcrossOptionalShortCircuitBoundaries() {
        val conditions = listOf<MethodCondition<TypeConditionFixtures>.() -> Unit>(
            { name = "plain"; parameters(String::class, "com.example.Missing") },
            { name = "mixed"; parameters(Int::class, "com.example.Missing") },
            { name = "plain"; parametersNot(String::class, "com.example.Missing") },
            { name = "mixed"; parametersNot(Int::class, "com.example.Missing") },
            { name = "exceptions"; exceptionTypes("com.example.Missing") },
            { name = "exceptions"; exceptionTypes(String::class, "com.example.Missing") },
            { name = "exceptions"; exceptionTypesNot("com.example.Missing") },
            { name = "exceptions"; exceptionTypesNot(String::class, "com.example.Missing") },
            { name = "plain"; returnType("com.example.Missing") }
        )
        val optional = resolver.optional(silent = true)

        conditions.forEach { condition -> assertEquals(emptyList<String>(), optional.method(condition).map { it.self.name }) }
    }

    /** Single-type conditions reject vague types even when no members reach their filter. */
    @Test
    fun vagueSingleTypesAreRejectedBeforeMemberFiltering() {
        val vagueTypes = listOf(VagueType, VagueType::class, VagueType::class.java, VagueType::class.java.name)

        vagueTypes.forEach { vagueType ->
            assertThrows(IllegalStateException::class.java) { resolver.method { name = "absent"; returnType(vagueType) } }
            assertThrows(IllegalStateException::class.java) {
                TypeConditionFixtures::class.resolve().optional(silent = true).method { name = "absent"; returnType(vagueType) }
            }
            assertThrows(IllegalStateException::class.java) { TypeConditionFixtures::class.resolve().field { name = "absent"; type(vagueType) } }
            assertThrows(IllegalStateException::class.java) { TypeConditionFixtures::class.resolve().optional(silent = true).field { name = "absent"; type(vagueType) } }
        }
    }

    /** Vague types remain valid placeholders for parameter and exception positions. */
    @Test
    fun vagueTypesMatchParameterAndExceptionPositions() {
        assertEquals(listOf("mixed"), resolver.method { name = "mixed"; parameters(VagueType, String::class) }.map { it.self.name })
        assertEquals(listOf("exceptions"), resolver.method { exceptionTypes(VagueType, VagueType) }.map { it.self.name })
    }

    /** Default bounds and an explicit Object upper bound match unbounded wildcards. */
    @Test
    fun wildcardMatcherWithDefaultBoundsMatchesUnboundedWildcard() {
        assertEquals(listOf("unbounded"), wildcardMethods(WildcardTypeMatcher()))
        assertEquals(listOf("unbounded"), wildcardMethods(WildcardTypeMatcher(upperBounds = listOf(Any::class.toTypeMatcher()))))
    }

    /** Wildcard conditions distinguish upper and lower bounds. */
    @Test
    fun wildcardMatcherMatchesBounds() {
        assertEquals(listOf("upperBounded"), wildcardMethods(WildcardTypeMatcher(upperBounds = listOf(Number::class.toTypeMatcher()))))
        assertEquals(listOf("lowerBounded"), wildcardMethods(WildcardTypeMatcher(lowerBounds = listOf(Number::class.toTypeMatcher()))))
    }

    /** Repeated type parameter matchers are applied at each position in positive and negative conditions. */
    @Test
    fun typeParametersPreservesDuplicateMatchersByPosition() {
        val numberBound = NumberBoundTypeVarMatcher
        assertEquals(
            listOf("pairNumberTypeParams"),
            resolver.method { typeParameters(numberBound, numberBound) }.map { it.self.name }
        )
        assertEquals(
            listOf("mixedTypeParams", "singleNumberTypeParam"),
            resolver.method { emptyTypeParametersNot(); typeParametersNot(numberBound, numberBound) }.map { it.self.name }.sorted()
        )
    }

    /** System class conditions can resolve application types without treating them as missing. */
    @Test
    fun systemClassConditionsResolveApplicationTypes() {
        val typeName = MethodCondition::class.java.name
        val previous = ClassLoaderProvider.classLoader
        try {
            ClassLoaderProvider.classLoader = null
            assertThrows(NoSuchMethodException::class.java) {
                Any::class.resolve().method { name = "equals"; parameters(typeName) }
            }
            assertEquals(listOf("equals"), Any::class.resolve().method {
                name = "equals"; parametersNot(typeName)
            }.map { it.self.name })
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** Configured providers resolve isolated application types for system class conditions. */
    @Test
    fun systemClassConditionsUseConfiguredProvider() {
        val loader = isolatedLoader()
        val token = loader.loadClass(TypeConditionFixtures.LoaderToken::class.java.name)
        val previous = ClassLoaderProvider.classLoader
        try {
            ClassLoaderProvider.classLoader = loader
            assertThrows(NoSuchMethodException::class.java) {
                Any::class.resolve().method { name = "equals"; parameters(token.name) }
            }
            assertEquals(listOf("equals"), Any::class.resolve().method {
                name = "equals"; parametersNot(token.name)
            }.map { it.self.name })
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** Explicit extension loaders do not fall back to a provider that can load the type. */
    @Test
    fun explicitExtensionLoaderDoesNotFallBack() {
        val previous = ClassLoaderProvider.classLoader
        val loader = object : ClassLoader(null) {
            override fun loadClass(name: String, resolve: Boolean): Class<*> = throw ClassNotFoundException(name)
        }
        try {
            ClassLoaderProvider.classLoader = MethodCondition::class.java.classLoader
            assertThrows(ClassNotFoundException::class.java) { MethodCondition::class.java.name.toClass(loader) }
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** Declaring loaders retain their own class identities even when the provider has the same names. */
    @Test
    fun declaringLoaderKeepsSameNamedTypes() {
        val loader = isolatedLoader()
        val declaringClass = loader.loadClass(TypeConditionFixtures::class.java.name)
        val token = loader.loadClass(TypeConditionFixtures.LoaderToken::class.java.name)
        val previous = ClassLoaderProvider.classLoader
        try {
            ClassLoaderProvider.classLoader = TypeConditionFixtures::class.java.classLoader
            val method = declaringClass.resolve().firstMethod {
                name = "loaderToken"; parameters(token.name); returnType(token.name)
            }
            assertEquals(token, method.self.returnType)
            assertEquals(listOf(token), method.self.parameterTypes.toList())
            assertEquals(emptyList<String>(), declaringClass.resolve().optional(silent = true).method {
                name = "loaderToken"; parametersNot(token.name)
            }.map { it.self.name })
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** A missing provider class falls back to the library loader. */
    @Test
    fun missingProviderTypeFallsBackToLibraryLoader() {
        val previous = ClassLoaderProvider.classLoader
        val typeName = MethodCondition::class.java.name
        try {
            ClassLoaderProvider.classLoader = object : ClassLoader(null) {
                override fun loadClass(name: String, resolve: Boolean): Class<*> = throw ClassNotFoundException(name)
            }
            assertEquals(listOf("equals"), Any::class.resolve().method {
                name = "equals"; parametersNot(typeName)
            }.map { it.self.name })
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** Provider linkage and security failures are preserved instead of triggering another loader. */
    @Test
    fun providerFailuresDoNotFallBack() {
        val previous = ClassLoaderProvider.classLoader
        val typeName = MethodCondition::class.java.name
        try {
            listOf(LinkageError("broken type"), SecurityException("blocked type")).forEach { failure ->
                ClassLoaderProvider.classLoader = object : ClassLoader(null) {
                    override fun loadClass(name: String, resolve: Boolean): Class<*> = throw failure
                }
                listOf(typeName, "[L$typeName;", "[[L$typeName;").forEach { conditionType ->
                    val thrown = assertThrows(failure.javaClass) {
                        Any::class.resolve().method { name = "equals"; parametersNot(conditionType) }
                    }
                    assertSame(failure, thrown)
                    assertEquals(emptyList<String>(), Any::class.resolve().optional(silent = true).method {
                        name = "equals"; parametersNot(conditionType)
                    }.map { it.self.name })
                }
            }
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** Missing types remain nonmatching in positive and negative optional system class conditions. */
    @Test
    fun missingSystemClassConditionsFailClosed() {
        val scope = Any::class.resolve().optional(silent = true)

        assertEquals(emptyList<String>(), scope.method { name = "equals"; parameters("com.example.Missing") }.map { it.self.name })
        assertEquals(emptyList<String>(), scope.method { name = "equals"; parametersNot("com.example.Missing") }.map { it.self.name })
    }

    /** Reference and primitive array names retain their dimensions and component identities. */
    @Test
    fun arrayTypeNamesPreserveComponents() {
        val loader = isolatedLoader()
        val declaringClass = loader.loadClass(TypeConditionFixtures::class.java.name)
        val tokenArray = loader.loadClass(TypeConditionFixtures::class.java.name).getDeclaredMethod(
            "loaderArrays", ArrayClass(ArrayClass(loader.loadClass(TypeConditionFixtures.LoaderToken::class.java.name)))
        ).returnType
        val previous = ClassLoaderProvider.classLoader
        try {
            ClassLoaderProvider.classLoader = TypeConditionFixtures::class.java.classLoader
            val method = declaringClass.resolve().firstMethod {
                name = "loaderArrays"; parameters(tokenArray.name); returnType(tokenArray.name)
            }
            assertEquals(tokenArray, method.self.returnType)
            assertEquals(listOf("primitiveArrays"), resolver.method {
                name = "primitiveArrays"; parameters("[[I"); returnType("[[I")
            }.map { it.self.name })
            ClassLoaderProvider.classLoader = object : ClassLoader(null) {
                override fun loadClass(name: String, resolve: Boolean): Class<*> = throw ClassNotFoundException(name)
            }
            assertEquals(listOf("equals"), Any::class.resolve().method {
                name = "equals"; parametersNot("[[L${MethodCondition::class.java.name};")
            }.map { it.self.name })
        } finally {
            ClassLoaderProvider.classLoader = previous
        }
    }

    /** Invalid array descriptors remain missing types rather than resolving their apparent components. */
    @Test
    fun invalidArrayDescriptorsAreRejected() {
        val invalid = listOf("[Ljava.lang.String", "[L;", "[Ljava/lang/String;", "[Ljava.lang.String;;", "[V", "[".repeat(256) + "Ljava.lang.String;")

        invalid.forEach { typeName ->
            assertThrows(ClassNotFoundException::class.java) {
                resolver.method { name = "plain"; parameters(typeName) }
            }
            assertEquals(emptyList<String>(), TypeConditionFixtures::class.resolve().optional(silent = true).method {
                name = "plain"; parametersNot(typeName)
            }.map { it.self.name })
        }
    }

    private fun isolatedLoader(): ClassLoader {
        val apkPath = InstrumentationRegistry.getInstrumentation().context.packageCodePath
        return PathClassLoader(apkPath, ClassLoader.getSystemClassLoader().parent)
    }

    private object NumberBoundTypeVarMatcher : TypeMatcher {
        override fun matches(type: Type) = type is TypeVariable<*> && type.bounds.singleOrNull() == Number::class.java
    }
}