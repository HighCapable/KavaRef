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
 * This file is created by fankes on 2026/12/4.
 */
package com.highcapable.kavaref.demo.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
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
import org.junit.runner.RunWith

/**
 * Typed annotation predicates expose declared repetitions while raw predicates keep their containers.
 * Validation, replacement, copying, and merging are checked through member lookup results.
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 24)
class AnnotationsByTypeInstrumentedTest {

    private val resolver get() = AnnotationsByTypeFixtures::class.resolve()

    private fun names(condition: MethodCondition<AnnotationsByTypeFixtures>) = resolver.method(condition).map { it.self.name }.sorted()

    @Test
    fun repetitionsKeepCountOrderAndValuesForEveryMemberKind() {
        val expected = listOf(10, 20)
        val predicate: (List<Annotation>) -> Boolean = { annotations -> annotations.map { (it as AnnotationsByTypeFixtures.Mark).value } == expected }

        val fields = resolver.field { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        val methods = resolver.method { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        val constructors = resolver.constructor { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }

        assertEquals(listOf("repeated"), fields.map { it.self.name })
        assertEquals(listOf("repeated"), methods.map { it.self.name })
        assertEquals(listOf(emptyList<Class<*>>()), constructors.map { it.self.parameterTypes.toList() })
    }

    @Test
    fun directAnnotationsProduceOneValueForEveryMemberKind() {
        val predicate: (List<Annotation>) -> Boolean = { annotations -> annotations.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(30) }

        val fields = resolver.field { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        val methods = resolver.method { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        val constructors = resolver.constructor { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }

        assertEquals(listOf("single"), fields.map { it.self.name })
        assertEquals(listOf("single"), methods.map { it.self.name })
        assertEquals(listOf(listOf(String::class.java)), constructors.map { it.self.parameterTypes.toList() })
    }

    @Test
    fun absentAnnotationsAndEmptyContainersProduceEmptyListsForEveryMemberKind() {
        val fields = resolver.field { annotations(AnnotationsByTypeFixtures.Mark::class) { it.isEmpty() } }
        val methods = resolver.method { annotations(AnnotationsByTypeFixtures.Mark::class) { it.isEmpty() } }
        val constructors = resolver.constructor { annotations(AnnotationsByTypeFixtures.Mark::class) { it.isEmpty() } }

        assertEquals(listOf("empty", "none", "otherOnly"), fields.map { it.self.name }.sorted())
        assertEquals(listOf("empty", "none", "otherOnly"), methods.map { it.self.name }.sorted())
        assertEquals(listOf("boolean", "int"), constructors.map { it.self.parameterTypes.single().name }.sorted())
    }

    @Test
    fun annotationInstancesClassesAndNamesSelectTheSameType() {
        val instance = AnnotationsByTypeFixtures::class.java.getDeclaredMethod("single").getDeclaredAnnotation(AnnotationsByTypeFixtures.Mark::class.java)
        val types = listOf(instance, AnnotationsByTypeFixtures.Mark::class, AnnotationsByTypeFixtures.Mark::class.java, AnnotationsByTypeFixtures.Mark::class.java.name)

        types.forEach { type ->
            val fields = resolver.field { annotations(type) { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) } }
            val methods = resolver.method { annotations(type) { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) } }
            val constructors = resolver.constructor { annotations(type) { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) } }

            assertEquals(listOf("repeated"), fields.map { it.self.name })
            assertEquals(listOf("repeated"), methods.map { it.self.name })
            assertEquals(listOf(0), constructors.map { it.self.parameterTypes.size })
        }
    }

    @Test
    fun rawAnnotationPredicatesKeepContainersAndCombineWithTypedPredicates() {
        val raw: (List<Annotation>) -> Boolean = { it.singleOrNull() is AnnotationsByTypeFixtures.Marks }
        val typed: (List<Annotation>) -> Boolean = { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) }
        val fields = resolver.field { annotations(raw); annotations(AnnotationsByTypeFixtures.Mark::class, typed) }
        val methods = resolver.method { annotations(raw); annotations(AnnotationsByTypeFixtures.Mark::class, typed) }
        val constructors = resolver.constructor { annotations(raw); annotations(AnnotationsByTypeFixtures.Mark::class, typed) }
        val containers = resolver.method { annotations(AnnotationsByTypeFixtures.Marks::class) }
        val direct = resolver.method { annotations(AnnotationsByTypeFixtures.Mark::class) }
        val incompatible = resolver.optional(silent = true).method {
            annotations { it.singleOrNull() is AnnotationsByTypeFixtures.Mark }
            annotations(AnnotationsByTypeFixtures.Mark::class, typed)
        }

        assertEquals(listOf("repeated"), fields.map { it.self.name })
        assertEquals(listOf("repeated"), methods.map { it.self.name })
        assertEquals(listOf(0), constructors.map { it.self.parameterTypes.size })
        assertEquals(listOf("empty", "repeated"), containers.map { it.self.name }.sorted())
        assertEquals(listOf("single"), direct.map { it.self.name })
        assertTrue(incompatible.isEmpty())
    }

    @Test
    fun settingTypedPredicateAgainReplacesBothTypeAndPredicate() {
        val condition = MethodCondition<AnnotationsByTypeFixtures>()
            .annotations(AnnotationsByTypeFixtures.Mark::class) { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) }
        condition.annotations(AnnotationsByTypeFixtures.Other::class) { values -> values.singleOrNull().let { it is AnnotationsByTypeFixtures.Other && it.value == 7 } }

        assertEquals(listOf("otherOnly"), names(condition))
    }

    @Test
    fun copiesRetainTypedPredicatesForEveryMemberKind() {
        val predicate: (List<Annotation>) -> Boolean = { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) }
        val field = FieldCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Mark::class, predicate)
        val method = MethodCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Mark::class, predicate)
        val constructor = ConstructorCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Mark::class, predicate)

        assertEquals(listOf("repeated"), resolver.field(field.copy()).map { it.self.name })
        assertEquals(listOf("repeated"), names(method.copy()))
        assertEquals(listOf(0), resolver.constructor(constructor.copy()).map { it.self.parameterTypes.size })
        val changed = method.copy().annotations(AnnotationsByTypeFixtures.Other::class) { it.singleOrNull() is AnnotationsByTypeFixtures.Other }
        assertEquals(listOf("otherOnly"), names(changed))
        assertEquals(listOf("repeated"), names(method))
    }

    @Test
    fun mergesRetainUnspecifiedTypedPredicatesAndReplaceSuppliedPairs() {
        val predicate: (List<Annotation>) -> Boolean = { values -> values.map { (it as AnnotationsByTypeFixtures.Mark).value } == listOf(10, 20) }
        val original = MethodCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Mark::class, predicate)
        val merged = original.copy()
        merged mergeWith MethodCondition<AnnotationsByTypeFixtures>().name { it != "none" }
        assertEquals(listOf("repeated"), names(merged.copy()))

        merged mergeWith MethodCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Other::class) {
            it.singleOrNull().let { value -> value is AnnotationsByTypeFixtures.Other && value.value == 7 }
        }

        assertEquals(listOf("otherOnly"), names(merged.copy()))
        assertEquals(listOf("repeated"), names(original))
    }

    @Test
    fun fieldAndConstructorMergesReplaceTheTypedPair() {
        val fields = FieldCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Mark::class) { it.size == 2 }
        fields mergeWith FieldCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Other::class) {
            it.singleOrNull().let { value -> value is AnnotationsByTypeFixtures.Other && value.value == 7 }
        }
        val constructors = ConstructorCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Mark::class) { it.size == 2 }
        constructors mergeWith ConstructorCondition<AnnotationsByTypeFixtures>().annotations(AnnotationsByTypeFixtures.Marks::class) {
            it.singleOrNull().let { value -> value is AnnotationsByTypeFixtures.Marks && value.value.isEmpty() }
        }

        assertEquals(listOf("otherOnly"), resolver.field(fields).map { it.self.name })
        assertEquals(listOf("boolean"), resolver.constructor(constructors).map { it.self.parameterTypes.single().name })
    }

    @Test
    fun nonAnnotationAndVagueTypesAreRejectedBeforeMemberFiltering() {
        val types = listOf(String::class, String::class.java, String::class.java.name, VagueType, VagueType::class, VagueType::class.java, VagueType::class.java.name)

        types.forEach { type ->
            var calls = 0
            val predicate: (List<Annotation>) -> Boolean = { calls++; true }

            assertThrows(IllegalArgumentException::class.java) { resolver.field { name = "absent"; annotations(type, predicate) } }
            assertThrows(IllegalArgumentException::class.java) { resolver.method { name = "absent"; annotations(type, predicate) } }
            assertThrows(IllegalArgumentException::class.java) { resolver.constructor { name = "absent"; annotations(type, predicate) } }
            assertThrows(IllegalArgumentException::class.java) { resolver.optional(silent = true).field { annotations(type, predicate) } }
            assertThrows(IllegalArgumentException::class.java) { resolver.optional(silent = true).method { annotations(type, predicate) } }
            assertThrows(IllegalArgumentException::class.java) { resolver.optional(silent = true).constructor { annotations(type, predicate) } }
            assertEquals(0, calls)
        }
    }

    @Test
    fun missingAnnotationTypeThrowsBeforeMemberFilteringAndFailsClosedWhenOptional() {
        var calls = 0
        val type = "com.example.MissingAnnotation"
        val predicate: (List<Annotation>) -> Boolean = { calls++; true }

        assertThrows(ClassNotFoundException::class.java) { resolver.field { name = "absent"; annotations(type, predicate) } }
        assertThrows(ClassNotFoundException::class.java) { resolver.method { name = "absent"; annotations(type, predicate) } }
        assertThrows(ClassNotFoundException::class.java) { resolver.constructor { name = "absent"; annotations(type, predicate) } }
        assertTrue(resolver.optional(silent = true).field { name = "repeated"; annotations(type, predicate) }.isEmpty())
        assertTrue(resolver.optional(silent = true).method { name = "repeated"; annotations(type, predicate) }.isEmpty())
        assertTrue(resolver.optional(silent = true).constructor { emptyParameters(); annotations(type, predicate) }.isEmpty())
        assertEquals(0, calls)
    }

    @Test
    fun predicateExceptionsRejectCandidatesWithoutEscapingTheLookup() {
        val predicate: (List<Annotation>) -> Boolean = { error("annotation predicate failed") }
        val fieldFailure = assertThrows(NoSuchFieldException::class.java) {
            resolver.field { name = "repeated"; annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        }
        val methodFailure = assertThrows(NoSuchMethodException::class.java) {
            resolver.method { name = "repeated"; annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        }
        val constructorFailure = assertThrows(NoSuchMethodException::class.java) {
            resolver.constructor { emptyParameters(); annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }
        }

        listOf(fieldFailure, methodFailure, constructorFailure).forEach { assertTrue(it.message.orEmpty().contains("annotation predicate failed")) }
        assertTrue(resolver.optional(silent = true).field { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }.isEmpty())
        assertTrue(resolver.optional(silent = true).method { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }.isEmpty())
        assertTrue(resolver.optional(silent = true).constructor { annotations(AnnotationsByTypeFixtures.Mark::class, predicate) }.isEmpty())
    }

}
