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
@file:Suppress("SameParameterValue")

package com.highcapable.kavaref.demo

import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.ConstructorCondition
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.type.VagueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Annotation conditions match member and parameter annotations and validate unresolved types.
 */
class AnnotationConditionTest {

    private val resolver = AnnotationConditionFixtures::class.resolve()

    private fun names(condition: MethodCondition<AnnotationConditionFixtures>.() -> Unit) =
        resolver.optional(silent = true).method(condition).map { it.self.name }.sorted()

    private fun annotatedNames(condition: MethodCondition<AnnotationConditionFixtures>.() -> Unit) =
        names(condition).filter { it in listOf("both", "firstOnly", "none") }

    private fun annotationConditions(type: Any) = listOf<MethodCondition<AnnotationConditionFixtures>.() -> Unit>(
        { name = "none"; annotations(type) },
        { name = "none"; annotationsNot(type) },
        { name = "none"; parameterAnnotations(setOf(type)) },
        { name = "none"; parameterAnnotationsNot(setOf(type)) },
        { name = "none"; annotatedReturnType(type) },
        { name = "none"; annotatedReturnTypeNot(type) },
        { name = "staticValue"; annotatedReceiverType(type) },
        { name = "staticValue"; annotatedReceiverTypeNot(type) },
        { name = "none"; annotatedParameterTypes(setOf(type)) },
        { name = "none"; annotatedParameterTypesNot(setOf(type)) },
        { name = "none"; annotatedExceptionTypes(setOf(type)) },
        { name = "none"; annotatedExceptionTypesNot(setOf(type)) },
        { name = "annotatedParameters"; parameterAnnotations(setOf(AnnotationConditionFixtures.First::class), setOf(type)) },
        { name = "annotatedParameters"; parameterAnnotationsNot(setOf(AnnotationConditionFixtures.First::class), setOf(type)) },
        { name = "typeAnnotatedParameters"; annotatedParameterTypes(setOf(AnnotationConditionFixtures.SecondType::class), setOf(type)) },
        { name = "typeAnnotatedParameters"; annotatedParameterTypesNot(setOf(AnnotationConditionFixtures.SecondType::class), setOf(type)) },
        { name = "typeAnnotatedExceptions"; annotatedExceptionTypes(setOf(AnnotationConditionFixtures.SecondType::class), setOf(type)) },
        { name = "typeAnnotatedExceptions"; annotatedExceptionTypesNot(setOf(AnnotationConditionFixtures.SecondType::class), setOf(type)) },
        { name = "absent"; annotations(type) },
        { name = "both"; annotations(AnnotationConditionFixtures.First::class, type) }
    )

    @Test
    fun unresolvedAnnotationTypesThrowAcrossShortCircuitBoundaries() {
        val conditions = annotationConditions("com.example.Missing")

        conditions.forEach { condition ->
            assertThrows(ClassNotFoundException::class.java) { resolver.method(condition) }
        }
    }

    @Test
    fun unresolvedAnnotationTypesDoNotMatchInOptionalMode() {
        val conditions = annotationConditions("com.example.Missing")

        conditions.forEach { condition -> assertEquals(emptyList<String>(), names(condition)) }
    }

    @Test
    fun vagueAnnotationRepresentationsMatchRequiredSubsetsAndEmptySets() {
        val vagueTypes = listOf(VagueType, VagueType::class, VagueType::class.java, VagueType::class.java.name)

        vagueTypes.forEach { vagueType ->
            assertEquals(listOf("both", "firstOnly", "none"), annotatedNames { annotations(vagueType) })
            assertEquals(listOf("both", "firstOnly"), annotatedNames { annotations(AnnotationConditionFixtures.First::class, vagueType) })
            assertEquals(listOf("none"), annotatedNames { annotationsNot(AnnotationConditionFixtures.First::class, vagueType) })
            assertEquals(emptyList<String>(), annotatedNames { annotationsNot(vagueType) })
        }
    }

    @Test
    fun unresolvedAnnotationTypesWithWildcardValidateBeforeFilteringAndFailClosed() {
        val conditions = listOf<MethodCondition<AnnotationConditionFixtures>.() -> Unit>(
            { name = "absent"; annotations(VagueType, "com.example.Missing") },
            { name = "none"; annotationsNot("com.example.Missing", VagueType) },
            { name = "none"; parameterAnnotations(setOf(VagueType, "com.example.Missing")) },
            { name = "annotatedParameters"; parameterAnnotationsNot(emptySet(), setOf("com.example.Missing", VagueType)) },
            { name = "absent"; annotatedReturnType(VagueType, "com.example.Missing") },
            { name = "none"; annotatedReturnTypeNot("com.example.Missing", VagueType) },
            { name = "staticValue"; annotatedReceiverType(VagueType, "com.example.Missing") },
            { name = "staticValue"; annotatedReceiverTypeNot("com.example.Missing", VagueType) },
            { name = "none"; annotatedParameterTypes(setOf(VagueType, "com.example.Missing")) },
            { name = "typeAnnotatedParameters"; annotatedParameterTypesNot(emptySet(), setOf("com.example.Missing", VagueType)) },
            { name = "none"; annotatedExceptionTypes(setOf(VagueType, "com.example.Missing")) },
            { name = "typeAnnotatedExceptions"; annotatedExceptionTypesNot(emptySet(), setOf("com.example.Missing", VagueType)) }
        )

        conditions.forEach { condition ->
            assertThrows(ClassNotFoundException::class.java) { AnnotationConditionFixtures::class.resolve().method(condition) }
            assertEquals(emptyList<String>(), names(condition))
        }
    }

    @Test
    fun annotationsMatchExactAnnotations() {
        assertEquals(listOf("firstOnly"), annotatedNames { annotations(AnnotationConditionFixtures.First::class) })
        assertEquals(listOf("both"), annotatedNames { annotations(AnnotationConditionFixtures.Second::class, AnnotationConditionFixtures.First::class) })
    }

    @Test
    fun annotationPredicateMatchesAnnotationValues() {
        val fields = resolver.field { annotations { values -> values.any { it is AnnotationConditionFixtures.Defaults && it.count == 2 } } }

        assertEquals(listOf("doubleCount"), fields.map { it.self.name })
        assertEquals(listOf("none"), annotatedNames { annotations { it.isEmpty() } })
    }

    @Test
    fun annotationsNotExcludeExactAnnotations() {
        assertEquals(listOf("both", "none"), annotatedNames { annotationsNot(AnnotationConditionFixtures.First::class) })
        assertEquals(listOf("firstOnly", "none"), annotatedNames { annotationsNot(AnnotationConditionFixtures.Second::class, AnnotationConditionFixtures.First::class) })
    }

    @Test
    fun parameterAnnotationsMatchExactAnnotationsByPosition() {
        fun find(vararg annotations: Set<Any>) = names { name = "annotatedParameters"; parameterAnnotations(*annotations) }.size
        assertEquals(1, find(setOf(AnnotationConditionFixtures.Second::class, AnnotationConditionFixtures.First::class), setOf(AnnotationConditionFixtures.Second::class)))
        assertEquals(0, find(setOf(AnnotationConditionFixtures.First::class), setOf(AnnotationConditionFixtures.Second::class)))
        assertEquals(0, find(setOf(AnnotationConditionFixtures.Second::class), setOf(AnnotationConditionFixtures.First::class, AnnotationConditionFixtures.Second::class)))
    }

    @Test
    fun parameterAnnotationPredicateKeepsUnannotatedPositions() {
        val marked = resolver.constructor {
            parameterAnnotations { groups ->
                groups.size == 3 && groups[0].any { it is AnnotationConditionFixtures.First } &&
                    groups[0].any { it is AnnotationConditionFixtures.Second } && groups[1].isEmpty() &&
                    groups[2].singleOrNull() is AnnotationConditionFixtures.Second
            }
        }
        val noParameters = resolver.constructor { parameterAnnotations { it.isEmpty() } }

        assertEquals(listOf(3), marked.map { it.self.parameterTypes.size })
        assertEquals(listOf(0), noParameters.map { it.self.parameterTypes.size })
    }

    @Test
    fun parameterAnnotationsNotExcludeExactAnnotationsByPosition() {
        fun find(vararg annotations: Set<Any>) = names { name = "annotatedParameters"; parameterAnnotationsNot(*annotations) }.size
        assertEquals(1, find(setOf(AnnotationConditionFixtures.First::class), setOf(AnnotationConditionFixtures.Second::class)))
        assertEquals(0, find(setOf(AnnotationConditionFixtures.First::class, AnnotationConditionFixtures.Second::class), setOf(AnnotationConditionFixtures.Second::class)))
    }

    @Test
    fun annotatedReturnTypeMatchesExactAnnotations() {
        assertEquals(listOf("annotatedReturn"), names { annotatedReturnType(AnnotationConditionFixtures.SecondType::class, AnnotationConditionFixtures.FirstType::class) })
        assertEquals(emptyList<String>(), names { annotatedReturnType(AnnotationConditionFixtures.SecondType::class) })
    }

    @Test
    fun annotatedParameterTypesMatchExactAnnotationsByPosition() {
        fun find(vararg types: Set<Any>) = names { name = "typeAnnotatedParameters"; annotatedParameterTypes(*types) }.size
        fun findNot(vararg types: Set<Any>) = names { name = "typeAnnotatedParameters"; annotatedParameterTypesNot(*types) }.size
        assertEquals(1, find(setOf(AnnotationConditionFixtures.FirstType::class), setOf(AnnotationConditionFixtures.SecondType::class)))
        assertEquals(0, find(setOf(AnnotationConditionFixtures.SecondType::class), setOf(AnnotationConditionFixtures.FirstType::class)))
        assertEquals(0, find(setOf(AnnotationConditionFixtures.FirstType::class, AnnotationConditionFixtures.SecondType::class)))
        assertEquals(0, findNot(setOf(AnnotationConditionFixtures.FirstType::class), setOf(AnnotationConditionFixtures.SecondType::class)))
        assertEquals(1, findNot(setOf(AnnotationConditionFixtures.SecondType::class), setOf(AnnotationConditionFixtures.FirstType::class)))
    }

    @Test
    fun annotatedExceptionTypesMatchExactAnnotationsByPosition() {
        assertEquals(listOf("typeAnnotatedExceptions"), names { annotatedExceptionTypes(setOf(AnnotationConditionFixtures.FirstType::class)) })
        assertEquals(emptyList<String>(), names { annotatedExceptionTypes(setOf(AnnotationConditionFixtures.SecondType::class)) })
    }

    @Test
    fun annotatedReceiverTypeDoesNotMatchExecutablesWithoutReceiver() {
        assertEquals(emptyList<String>(), names { annotatedReceiverType(AnnotationConditionFixtures.First::class) })
        assertTrue("staticValue" in names { annotatedReceiverTypeNot(AnnotationConditionFixtures.First::class) })
    }

    @Test
    fun constructorReturnTypeMatchesExactAnnotationsAndNot() {
        val constructors = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve()
        val first = AnnotationConditionFixtures.FirstType::class
        val second = AnnotationConditionFixtures.SecondType::class

        assertEquals(listOf(0), constructors.constructor { annotatedReturnType(second, first) }.map { it.self.parameterTypes.size })
        assertEquals(listOf(3), constructors.constructor { annotatedReturnTypeNot(second, first) }.map { it.self.parameterTypes.size })
        assertTrue(constructors.optional(silent = true).constructor { annotatedReturnType(first) }.isEmpty())
    }

    @Test
    fun innerConstructorReceiverMatchesAnnotationsWhileStaticNestedConstructorsHaveNoReceiver() {
        val inner = AnnotationConditionFixtures.TypeAnnotatedConstructors.Inner::class.resolve()
        val nested = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve()
        val first = AnnotationConditionFixtures.FirstType::class
        val second = AnnotationConditionFixtures.SecondType::class

        assertEquals(1, inner.constructor { annotatedReceiverType(second, first) }.size)
        assertTrue(inner.optional(silent = true).constructor { annotatedReceiverType(first) }.isEmpty())
        assertTrue(inner.optional(silent = true).constructor { annotatedReceiverTypeNot(second, first) }.isEmpty())
        assertTrue(nested.optional(silent = true).constructor { annotatedReceiverType(first) }.isEmpty())
        assertEquals(listOf(0, 3), nested.constructor { annotatedReceiverTypeNot(first) }.map { it.self.parameterTypes.size }.sorted())
    }

    @Test
    fun constructorAnnotatedParametersKeepPositionsAndUnannotatedGroups() {
        val constructors = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve()
        val first = setOf<Any>(AnnotationConditionFixtures.FirstType::class)
        val second = setOf<Any>(AnnotationConditionFixtures.SecondType::class)

        assertEquals(listOf(3), constructors.constructor { annotatedParameterTypes(first, emptySet(), second) }.map { it.self.parameterTypes.size })
        assertEquals(listOf(3), constructors.constructor { annotatedParameterTypes(first, setOf(VagueType), second) }.map { it.self.parameterTypes.size })
        assertTrue(constructors.optional(silent = true).constructor { annotatedParameterTypes(second, emptySet(), first) }.isEmpty())
        assertTrue(constructors.optional(silent = true).constructor { annotatedParameterTypes(first, second) }.isEmpty())
        assertTrue(constructors.optional(silent = true).constructor { parameterCount = 3; annotatedParameterTypesNot(first, emptySet(), second) }.isEmpty())
        assertEquals(listOf(3), constructors.constructor { parameterCount = 3; annotatedParameterTypesNot(second, emptySet(), first) }.map { it.self.parameterTypes.size })
    }

    @Test
    fun constructorAnnotatedExceptionsMatchDeclarationOrderAndNot() {
        val constructors = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve()
        val first = setOf<Any>(AnnotationConditionFixtures.FirstType::class)
        val second = setOf<Any>(AnnotationConditionFixtures.SecondType::class)

        assertEquals(listOf(3), constructors.constructor { annotatedExceptionTypes(first, second) }.map { it.self.parameterTypes.size })
        assertTrue(constructors.optional(silent = true).constructor { annotatedExceptionTypes(second, first) }.isEmpty())
        assertTrue(constructors.optional(silent = true).constructor { annotatedExceptionTypes(first) }.isEmpty())
        assertEquals(listOf(0), constructors.constructor { annotatedExceptionTypesNot(first, second) }.map { it.self.parameterTypes.size })
    }

    @Test
    fun missingConstructorTypeAnnotationsThrowAndFailClosedWhenOptional() {
        val missing = "com.example.MissingAnnotation"
        val conditions = listOf<ConstructorCondition<AnnotationConditionFixtures.TypeAnnotatedConstructors>.() -> Unit>(
            { annotatedReturnType(missing) },
            { annotatedReturnTypeNot(missing) },
            { annotatedReceiverType(missing) },
            { annotatedReceiverTypeNot(missing) },
            { annotatedParameterTypes(emptySet(), setOf(missing)) },
            { annotatedParameterTypesNot(emptySet(), setOf(missing)) },
            { annotatedExceptionTypes(emptySet(), setOf(missing)) },
            { annotatedExceptionTypesNot(emptySet(), setOf(missing)) }
        )

        conditions.forEach { condition ->
            assertThrows(ClassNotFoundException::class.java) { AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve().constructor(condition) }
            assertTrue(AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve().optional(silent = true).constructor(condition).isEmpty())
        }
    }

    @Test
    fun defaultValueMatchesArrayContent() {
        val defaults = AnnotationConditionFixtures.Defaults::class.resolve()
        assertEquals(listOf("names"), defaults.method { defaultValue(arrayOf("a", "b")) }.map { it.self.name })
        assertEquals(listOf("numbers"), defaults.method { defaultValue(intArrayOf(1)) }.map { it.self.name })
        assertEquals(listOf("count"), defaults.method { defaultValue(1) }.map { it.self.name })
    }
}