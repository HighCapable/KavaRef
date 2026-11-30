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
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.matcher.WildcardTypeMatcher
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.parameterizedBy
import com.highcapable.kavaref.condition.matcher.extension.toTypeMatcher
import com.highcapable.kavaref.condition.type.VagueType
import org.junit.Assert.assertEquals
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

    private object NumberBoundTypeVarMatcher : TypeMatcher {
        override fun matches(type: Type) = type is TypeVariable<*> && type.bounds.singleOrNull() == Number::class.java
    }
}