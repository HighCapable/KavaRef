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
import com.highcapable.kavaref.condition.FieldCondition
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.extension.mergeWith
import com.highcapable.kavaref.condition.type.VagueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.AnnotatedParameterizedType
import java.lang.reflect.AnnotatedType
import java.lang.reflect.TypeVariable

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
    fun annotatedTypeMatchesOnlyTopLevelFieldTypeAnnotations() {
        val first = AnnotationConditionFixtures.FirstType::class
        val second = AnnotationConditionFixtures.SecondType::class.java
        val declared = resolver.field {
            annotations(AnnotationConditionFixtures.First::class)
            annotatedType { it.annotations.isEmpty() }
        }

        assertEquals(listOf("outer"), resolver.field { annotatedType(first) }.map { it.self.name })
        assertEquals(listOf("bothTypes"), resolver.field { annotatedType(second, first.java.name) }.map { it.self.name })
        assertEquals(listOf("declared"), declared.map { it.self.name })
        assertTrue(resolver.optional(silent = true).field { annotatedType(AnnotationConditionFixtures.First::class) }.isEmpty())
    }

    @Test
    fun annotatedTypeWildcardsAndNegationMatchTopLevelSets() {
        val first = AnnotationConditionFixtures.FirstType::class
        val exactNot = resolver.field { type(List::class); annotatedTypeNot(first) }
        val marked = resolver.field { annotatedType(first, VagueType) }
        val unmarked = resolver.field { type(List::class); annotatedTypeNot(first, VagueType) }

        assertEquals(listOf("bothTypes", "declared", "nested"), exactNot.map { it.self.name }.sorted())
        assertEquals(listOf("bothTypes", "outer"), marked.map { it.self.name }.sorted())
        assertEquals(listOf("declared", "nested"), unmarked.map { it.self.name }.sorted())
        assertTrue(resolver.optional(silent = true).field { annotatedTypeNot(VagueType) }.isEmpty())
    }

    @Test
    fun annotatedTypePredicateReadsFieldTypeArgumentsAndCombinesWithFixedConditions() {
        val first = AnnotationConditionFixtures.FirstType::class.java
        val hasItem: (AnnotatedType) -> Boolean = {
            it is AnnotatedParameterizedType && it.annotatedActualTypeArguments.any { argument ->
                argument.type == String::class.java && argument.getAnnotation(first)?.value == "item"
            }
        }
        val outer = resolver.field {
            annotatedType(first, VagueType)
            annotatedType { it.getAnnotation(first)?.value == "outer" }
        }

        assertEquals(listOf("outer"), outer.map { it.self.name })
        assertEquals(listOf("nested"), resolver.field { annotatedType(hasItem) }.map { it.self.name })
        assertTrue(resolver.optional(silent = true).field { annotatedType(first, VagueType); annotatedType(hasItem) }.isEmpty())
    }

    @Test
    fun fieldTypeAnnotationMergesReplaceOnlySuppliedConditionsOnTheCopy() {
        val first = AnnotationConditionFixtures.FirstType::class
        val second = AnnotationConditionFixtures.SecondType::class
        val original = FieldCondition<AnnotationConditionFixtures>()
            .annotatedType(first, VagueType)
            .annotatedTypeNot(first)
            .annotatedType { it is AnnotatedParameterizedType }
        val merged = original.copy()
        assertEquals(listOf("bothTypes"), resolver.field(merged.copy()).map { it.self.name })

        merged mergeWith FieldCondition<AnnotationConditionFixtures>().annotatedTypeNot(second, VagueType)
        assertEquals(listOf("outer"), resolver.field(merged.copy()).map { it.self.name })
        merged mergeWith FieldCondition<AnnotationConditionFixtures>().annotatedType(VagueType)
        assertEquals(listOf("declared", "nested", "outer"), resolver.field(merged.copy()).map { it.self.name }.sorted())
        merged mergeWith FieldCondition<AnnotationConditionFixtures>().annotatedType { it.type == Int::class.java }
        assertEquals(listOf("defaultCount", "doubleCount"), resolver.field(merged).map { it.self.name }.sorted())
        assertEquals(listOf("bothTypes"), resolver.field(original).map { it.self.name })
    }

    @Test
    fun unresolvedFieldTypeAnnotationsAreValidatedBeforeFilteringAndFailClosedWhenOptional() {
        val missing = "com.example.MissingAnnotation"
        val conditions = listOf<FieldCondition<AnnotationConditionFixtures>.() -> Unit>(
            { annotatedType(VagueType, missing) },
            { annotatedTypeNot(missing, VagueType) }
        )

        conditions.forEach { condition ->
            assertThrows(ClassNotFoundException::class.java) { AnnotationConditionFixtures::class.resolve().field { name = "absent"; condition() } }
            assertTrue(resolver.optional(silent = true).field(condition).isEmpty())
        }
    }

    @Test
    fun annotatedTypePredicateFailuresRejectFieldsAndReportTheCause() {
        val failure = assertThrows(NoSuchFieldException::class.java) {
            resolver.field { name = "outer"; annotatedType { error("field type failed") } }
        }

        assertTrue(failure.message.orEmpty().contains("field type failed"))
        assertTrue(resolver.optional(silent = true).field { annotatedType { error("field type failed") } }.isEmpty())
    }

    @Test
    fun annotatedReturnTypeMatchesExactAnnotations() {
        assertEquals(listOf("annotatedReturn"), names { annotatedReturnType(AnnotationConditionFixtures.SecondType::class, AnnotationConditionFixtures.FirstType::class) })
        assertEquals(emptyList<String>(), names { annotatedReturnType(AnnotationConditionFixtures.SecondType::class) })
    }

    @Test
    fun annotatedReturnTypePredicateReadsNestedTypeAnnotations() {
        val first = AnnotationConditionFixtures.FirstType::class.java
        val hasMarkedItem: (AnnotatedType) -> Boolean = {
            it is AnnotatedParameterizedType && it.annotatedActualTypeArguments.any { argument ->
                argument.type == String::class.java && argument.getAnnotation(first)?.value == "item"
            }
        }

        assertEquals(listOf("nestedReturn"), names { annotatedReturnType(hasMarkedItem) })
        assertEquals(emptyList<String>(), names { annotatedReturnType(first, VagueType); annotatedReturnType(hasMarkedItem) })
        assertEquals(listOf("staticValue"), names { annotatedReturnTypeNot(first, VagueType); annotatedReturnType { it.type == String::class.java } })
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
    fun annotatedParameterPredicatesMatchTypeUseAnnotationsInParameterOrder() {
        val first = AnnotationConditionFixtures.FirstType::class.java
        val second = AnnotationConditionFixtures.SecondType::class.java
        val marked: (List<AnnotatedType>) -> Boolean = { types ->
            types.size == 2 && types[0].isAnnotationPresent(first) && types[1].isAnnotationPresent(second)
        }

        assertEquals(listOf("typeAnnotatedParameters"), names { annotatedParameterTypes(marked) })
        assertTrue(names { annotatedParameterTypes(setOf(second), setOf(first)); annotatedParameterTypes(marked) }.isEmpty())
        assertTrue(names { annotatedParameterTypesNot(setOf(first), setOf(second)); annotatedParameterTypes(marked) }.isEmpty())
    }

    @Test
    fun constructorParameterPredicatesKeepUnannotatedPositionsAndEmptyListsAcrossCopiesAndMerges() {
        val constructors = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve()
        val original = ConstructorCondition<AnnotationConditionFixtures.TypeAnnotatedConstructors>().annotatedParameterTypes { types ->
            types.size == 3 && types[0].isAnnotationPresent(AnnotationConditionFixtures.FirstType::class.java) &&
                types[1].type == Int::class.javaPrimitiveType && types[1].annotations.isEmpty() &&
                types[2].isAnnotationPresent(AnnotationConditionFixtures.SecondType::class.java)
        }
        val merged = original.copy()
        assertEquals(listOf(3), constructors.constructor(merged.copy()).map { it.self.parameterCount })

        merged mergeWith ConstructorCondition<AnnotationConditionFixtures.TypeAnnotatedConstructors>().annotatedParameterTypes { it.isEmpty() }
        assertEquals(listOf(0), constructors.constructor(merged).map { it.self.parameterCount })
        assertEquals(listOf(3), constructors.constructor(original).map { it.self.parameterCount })
    }

    @Test
    fun annotatedParameterPredicateFailuresRejectCandidatesAndReportTheCause() {
        val failure = assertThrows(NoSuchMethodException::class.java) {
            resolver.method { name = "none"; annotatedParameterTypes { error("parameter type failed") } }
        }

        assertTrue(failure.message.orEmpty().contains("parameter type failed"))
        assertTrue(resolver.optional(silent = true).constructor { annotatedParameterTypes { error("parameter type failed") } }.isEmpty())
    }

    @Test
    fun annotatedExceptionTypesMatchExactAnnotationsByPosition() {
        assertEquals(listOf("typeAnnotatedExceptions"), names { annotatedExceptionTypes(setOf(AnnotationConditionFixtures.FirstType::class)) })
        assertEquals(emptyList<String>(), names { annotatedExceptionTypes(setOf(AnnotationConditionFixtures.SecondType::class)) })
    }

    @Test
    fun annotatedExceptionPredicateMatchesTypeAndAnnotationOnTheSameException() {
        val first = AnnotationConditionFixtures.FirstType::class.java
        val retryVariable: (List<AnnotatedType>) -> Boolean = { types ->
            types.any { it.type is TypeVariable<*> && it.getAnnotation(first)?.value == "retry" }
        }
        val concrete = names {
            annotatedExceptionTypes { types ->
                types.size == 2 && types[0].type is TypeVariable<*> && types[0].annotations.isEmpty() &&
                    types[1].type == IllegalStateException::class.java && types[1].getAnnotation(first)?.value == "retry"
            }
        }

        assertEquals(listOf("markedVariable"), names { annotatedExceptionTypes(retryVariable) })
        assertEquals(listOf("markedConcrete"), concrete)
    }

    @Test
    fun annotatedExceptionPredicateCombinesWithFixedConditions() {
        val first = setOf(AnnotationConditionFixtures.FirstType::class, VagueType)
        val anyGroup = setOf(VagueType)
        val twoExceptions: (List<AnnotatedType>) -> Boolean = { it.size == 2 }

        assertEquals(listOf("markedVariable"), names { annotatedExceptionTypes(first, anyGroup); annotatedExceptionTypes(twoExceptions) })
        assertEquals(listOf("markedConcrete"), names { annotatedExceptionTypesNot(first, anyGroup); annotatedExceptionTypes(twoExceptions) })
        assertEquals(emptyList<String>(), names { annotatedExceptionTypes(first, anyGroup); annotatedExceptionTypes { it.isEmpty() } })
    }

    @Test
    fun constructorExceptionPredicatesKeepDeclarationOrderAndEmptyListsAcrossCopiesAndMerges() {
        val constructors = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.resolve()
        val original = ConstructorCondition<AnnotationConditionFixtures.TypeAnnotatedConstructors>().annotatedExceptionTypes { types ->
            types.size == 2 && types[0].type == Exception::class.java && types[0].isAnnotationPresent(AnnotationConditionFixtures.FirstType::class.java) &&
                types[1].type == IllegalStateException::class.java && types[1].isAnnotationPresent(AnnotationConditionFixtures.SecondType::class.java)
        }
        val merged = original.copy()
        merged mergeWith ConstructorCondition<AnnotationConditionFixtures.TypeAnnotatedConstructors>().annotatedReceiverType { it == null }
        assertEquals(listOf(3), constructors.constructor(merged.copy()).map { it.self.parameterTypes.size })

        merged mergeWith ConstructorCondition<AnnotationConditionFixtures.TypeAnnotatedConstructors>().annotatedExceptionTypes { it.isEmpty() }
        assertEquals(listOf(0), constructors.constructor(merged).map { it.self.parameterTypes.size })
        assertEquals(listOf(3), constructors.constructor(original).map { it.self.parameterTypes.size })
    }

    @Test
    fun annotatedExceptionPredicateFailuresRejectCandidatesAndReportTheCause() {
        val failure = assertThrows(NoSuchMethodException::class.java) {
            resolver.method { name = "markedVariable"; annotatedExceptionTypes { error("exception predicate failed") } }
        }

        assertTrue(failure.message.orEmpty().contains("exception predicate failed"))
        assertTrue(resolver.optional(silent = true).constructor { annotatedExceptionTypes { error("exception predicate failed") } }.isEmpty())
    }

    @Test
    fun annotatedReceiverTypeDoesNotMatchExecutablesWithoutReceiver() {
        assertEquals(emptyList<String>(), names { annotatedReceiverType(AnnotationConditionFixtures.First::class) })
        assertTrue("staticValue" in names { annotatedReceiverTypeNot(AnnotationConditionFixtures.First::class) })
    }

    @Test
    fun annotatedReceiverTypePredicateDistinguishesAbsentUnannotatedAndAnnotatedReceivers() {
        val first = AnnotationConditionFixtures.FirstType::class.java
        val unannotated = names {
            name { it in listOf("staticValue", "none", "nestedReturn") }
            annotatedReceiverType { it != null && it.annotations.isEmpty() }
        }

        assertEquals(listOf("staticValue"), names { annotatedReceiverType { it == null } })
        assertEquals(listOf("none"), unannotated)
        assertEquals(listOf("nestedReturn"), names { annotatedReceiverType { it?.getAnnotation(first)?.value == "owner" } })
        assertEquals(emptyList<String>(), names { annotatedReceiverType(first); annotatedReceiverType { it == null } })
        assertEquals(emptyList<String>(), names { annotatedReceiverTypeNot(first); annotatedReceiverType { it?.getAnnotation(first) != null } })
    }

    @Test
    fun copiedAndMergedConditionsKeepIndependentReturnAndReceiverPredicates() {
        val original = MethodCondition<AnnotationConditionFixtures>()
            .annotatedReturnType { it.type == String::class.java }
            .annotatedReceiverType { it != null }
        val merged = original.copy()
        assertEquals(listOf("annotatedReturn"), resolver.method(merged.copy()).map { it.self.name })

        merged mergeWith MethodCondition<AnnotationConditionFixtures>().annotatedReturnType { it is AnnotatedParameterizedType }
        assertEquals(listOf("nestedReturn"), resolver.method(merged.copy()).map { it.self.name })

        merged mergeWith MethodCondition<AnnotationConditionFixtures>().annotatedReceiverType { it == null }
        assertTrue(resolver.optional(silent = true).method(merged).isEmpty())
        assertEquals(listOf("annotatedReturn"), resolver.method(original).map { it.self.name })
    }

    @Test
    fun annotatedTypePredicateFailuresRejectCandidatesAndReportTheCause() {
        val receiverFailure = assertThrows(NoSuchMethodException::class.java) {
            resolver.method { name = "staticValue"; annotatedReceiverType { error("receiver failed") } }
        }
        val returnFailure = assertThrows(NoSuchMethodException::class.java) {
            resolver.constructor { emptyParameters(); annotatedReturnType { error("return failed") } }
        }

        assertTrue(receiverFailure.message.orEmpty().contains("receiver failed"))
        assertTrue(returnFailure.message.orEmpty().contains("return failed"))
        assertTrue(resolver.optional(silent = true).method { annotatedReturnType { error("return failed") } }.isEmpty())
        assertTrue(resolver.optional(silent = true).constructor { annotatedReceiverType { error("receiver failed") } }.isEmpty())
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
    fun constructorPredicatesDistinguishTheEnclosingReceiverFromTheConstructedType() {
        val outer = AnnotationConditionFixtures.TypeAnnotatedConstructors::class.java
        val inner = AnnotationConditionFixtures.TypeAnnotatedConstructors.Inner::class.java
        val first = AnnotationConditionFixtures.FirstType::class.java
        val constructors = outer.resolve().constructor {
            annotatedReceiverType { it == null }
            annotatedReturnType { it.type == outer && it.isAnnotationPresent(first) }
        }
        val enclosed = inner.resolve().constructor {
            annotatedReceiverType { it?.type == outer && it.isAnnotationPresent(first) }
            annotatedReturnType { it.type == inner }
        }

        assertEquals(listOf(0), constructors.map { it.self.parameterTypes.size })
        assertEquals(1, enclosed.size)
        assertTrue(inner.resolve().optional(silent = true).constructor { annotatedReceiverType { it == null } }.isEmpty())
        assertTrue(outer.resolve().optional(silent = true).constructor { annotatedReceiverType { it != null } }.isEmpty())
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