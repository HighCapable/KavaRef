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

import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.ConstructorCondition
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.extension.mergeWith
import com.highcapable.kavaref.condition.matcher.WildcardTypeMatcher
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.parameterizedBy
import com.highcapable.kavaref.condition.matcher.extension.toTypeMatcher
import com.highcapable.kavaref.condition.type.VagueType
import com.highcapable.kavaref.extension.ArrayClass
import com.highcapable.kavaref.extension.ClassLoaderProvider
import com.highcapable.kavaref.extension.toClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable
import java.lang.reflect.WildcardType
import java.net.URLClassLoader

/**
 * Type conditions match generic and array types and respect class loader and unresolved-type boundaries.
 */
class TypeConditionTest {

    private val resolver = TypeConditionFixtures::class.resolve()

    private fun wildcardMethods(matcher: WildcardTypeMatcher) =
        resolver.method { genericParameters(List::class.parameterizedBy(matcher)) }.map { it.self.name }.sorted()

    @Test
    fun stringTypesMatchParameters() {
        assertEquals(listOf("named"), resolver.method { parameters("java.lang.String", "java.lang.String") }.map { it.self.name })
        assertEquals(listOf("mixed"), resolver.method { parameterCount = 2; parametersNot("java.lang.String", "java.lang.String") }.map { it.self.name })
    }

    @Test
    fun parameterPredicateMatchesDeclarationAndTypeAnnotationsAtTheirPositions() {
        val target = AnnotationConditionFixtures::class.resolve()
        val declared = target.method {
            parameters { types, params ->
                types == listOf(String::class.java, String::class.java) &&
                    params.first().isAnnotationPresent(AnnotationConditionFixtures.First::class.java) &&
                    params.last().isAnnotationPresent(AnnotationConditionFixtures.Second::class.java)
            }
        }
        val annotated = target.method {
            parameters { _, params -> params.lastOrNull()?.annotatedType?.isAnnotationPresent(AnnotationConditionFixtures.SecondType::class.java) == true }
        }

        assertEquals(listOf("annotatedParameters"), declared.map { it.self.name })
        assertEquals(listOf("typeAnnotatedParameters"), annotated.map { it.self.name })
    }

    @Test
    fun parameterPredicatesCombineWithFixedTypesAndEachOther() {
        val condition = MethodCondition<TypeConditionFixtures>().apply {
            parameters(VagueType, String::class)
            parameters { it.first() == Any::class.java }
            parameters { _, _ -> false }
            parameters { types, params -> types == params.map { it.type } && params.last().type == String::class.java }
        }

        assertEquals(listOf("mixed"), resolver.method(condition).map { it.self.name })
        val optional = resolver.optional(silent = true)
        assertTrue(optional.method(condition.copy().parametersNot(Any::class, String::class)).isEmpty())
        assertTrue(optional.method(condition.copy().parameters { _, params -> params.first().type == String::class.java }).isEmpty())
    }

    @Test
    fun constructorParameterPredicatesKeepEmptyListsAndIndependentCopies() {
        val target = AnnotationConditionFixtures::class.resolve()
        val original = ConstructorCondition<AnnotationConditionFixtures>().parameters { types, params ->
            types.size == 3 && params[1].annotations.isEmpty() && params.last().isAnnotationPresent(AnnotationConditionFixtures.Second::class.java)
        }
        val copy = original.copy()
        val merged = original.copy()
        merged mergeWith ConstructorCondition<AnnotationConditionFixtures>().parameters { types, params ->
            types.isEmpty() && params.isEmpty()
        }

        assertEquals(listOf(0), target.constructor(merged).map { it.self.parameterCount })
        assertEquals(listOf(3), target.constructor(copy).map { it.self.parameterCount })
        assertEquals(listOf(3), target.constructor(original).map { it.self.parameterCount })
    }

    @Test
    fun parameterPredicateFailuresRejectCandidatesAndReportTheCause() {
        val condition = MethodCondition<TypeConditionFixtures>().name("mixed").parameters { _, _ -> error("parameter failure") }
        val failure = assertThrows(NoSuchMethodException::class.java) { resolver.method(condition) }

        assertTrue(failure.message.orEmpty().contains("parametersWithTypesCondition: [!] (Runtime Condition)"))
        assertTrue(failure.message.orEmpty().contains("java.lang.IllegalStateException: parameter failure"))
        assertTrue(resolver.optional(silent = true).method(condition.copy()).isEmpty())
    }

    @Test
    fun unresolvedStringTypeIsNotMatchedInOptionalMode() {
        assertEquals(0, resolver.optional(silent = true).method { name = "plain"; parametersNot("com.example.Missing") }.size)
    }

    @Test
    fun unresolvedStringTypeThrowsInNormalMode() {
        assertThrows(ClassNotFoundException::class.java) {
            resolver.method { name = "plain"; parameters("com.example.Missing") }
        }
    }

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

    @Test
    fun vagueSingleTypesAreRejectedBeforeMemberFiltering() {
        val vagueTypes = listOf(VagueType, VagueType::class, VagueType::class.java, VagueType::class.java.name)

        vagueTypes.forEach { vagueType ->
            assertThrows(IllegalStateException::class.java) { resolver.method { name = "absent"; returnType(vagueType) } }
            assertThrows(IllegalStateException::class.java) {
                TypeConditionFixtures::class.resolve().optional(silent = true).method { name = "absent"; returnType(vagueType) }
            }
            assertThrows(IllegalStateException::class.java) { Any::class.resolve().field { type(vagueType) } }
            assertThrows(IllegalStateException::class.java) { Any::class.resolve().optional(silent = true).field { type(vagueType) } }
        }
    }

    @Test
    fun vagueTypesMatchParameterAndExceptionPositions() {
        assertEquals(listOf("mixed"), resolver.method { name = "mixed"; parameters(VagueType, String::class) }.map { it.self.name })
        assertEquals(listOf("exceptions"), resolver.method { exceptionTypes(VagueType, VagueType) }.map { it.self.name })
    }

    @Test
    fun exceptionTypePredicateKeepsDeclarationOrder() {
        val methods = resolver.method { exceptionTypes { it == listOf(IllegalArgumentException::class.java, IllegalStateException::class.java) } }

        assertEquals(listOf("exceptions"), methods.map { it.self.name })
    }

    @Test
    fun genericParameterPredicateMatchesWildcardLowerBound() {
        val methods = resolver.method {
            genericParameters { types ->
                val list = types.singleOrNull() as? ParameterizedType
                val argument = list?.actualTypeArguments?.singleOrNull() as? WildcardType
                list?.rawType == List::class.java && argument?.lowerBounds?.singleOrNull() == Number::class.java
            }
        }

        assertEquals(listOf("lowerBounded"), methods.map { it.self.name })
    }

    @Test
    fun typeParameterPredicateMatchesNamesAndBoundsInOrder() {
        val methods = resolver.method {
            typeParameters { variables ->
                variables.map { it.name } == listOf("A", "B") &&
                    variables.map { it.bounds.singleOrNull() } == listOf(Number::class.java, CharSequence::class.java)
            }
        }

        assertEquals(listOf("mixedTypeParams"), methods.map { it.self.name })
    }

    @Test
    fun wildcardMatcherWithDefaultBoundsMatchesUnboundedWildcard() {
        assertEquals(listOf("unbounded"), wildcardMethods(WildcardTypeMatcher()))
        assertEquals(listOf("unbounded"), wildcardMethods(WildcardTypeMatcher(upperBounds = listOf(Any::class.toTypeMatcher()))))
    }

    @Test
    fun wildcardMatcherMatchesBounds() {
        assertEquals(listOf("upperBounded"), wildcardMethods(WildcardTypeMatcher(upperBounds = listOf(Number::class.toTypeMatcher()))))
        assertEquals(listOf("lowerBounded"), wildcardMethods(WildcardTypeMatcher(lowerBounds = listOf(Number::class.toTypeMatcher()))))
    }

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

    @Test
    fun missingSystemClassConditionsFailClosed() {
        val scope = Any::class.resolve().optional(silent = true)

        assertEquals(emptyList<String>(), scope.method { name = "equals"; parameters("com.example.Missing") }.map { it.self.name })
        assertEquals(emptyList<String>(), scope.method { name = "equals"; parametersNot("com.example.Missing") }.map { it.self.name })
    }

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
        val classesPath = TypeConditionFixtures::class.java.protectionDomain.codeSource.location
        return URLClassLoader(arrayOf(classesPath), null)
    }

    private object NumberBoundTypeVarMatcher : TypeMatcher {
        override fun matches(type: Type) = type is TypeVariable<*> && type.bounds.singleOrNull() == Number::class.java
    }
}