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
 * This file is created by fankes on 2026/12/3.
 */
package com.highcapable.kavaref.demo

import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.matcher.WildcardTypeMatcher
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.parameterizedBy
import com.highcapable.kavaref.condition.matcher.extension.toTypeMatcher
import com.highcapable.kavaref.condition.type.VagueType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.ParameterizedType

/**
 * Vague types match individual generic types and annotation subsets without changing list boundaries.
 */
class VagueTypeTest {

    private val resolver = VagueTypeFixtures::class.resolve()

    private val representations = listOf(VagueType, VagueType::class, VagueType::class.java, VagueType::class.java.name)

    private fun names(condition: MethodCondition<VagueTypeFixtures>.() -> Unit) =
        resolver.optional(silent = true).method(condition).map { it.self.name }.sorted()

    @Test
    fun matcherAcceptsEveryReflectedTypeShape() {
        val fixture = TypeMatcherFixtures::class.java
        val wildcard = (fixture.getDeclaredField("anyList").genericType as ParameterizedType).actualTypeArguments.single()
        val types = listOf(
            String::class.java, Int::class.java, Void.TYPE, Array<String>::class.java,
            fixture.getDeclaredField("stringList").genericType,
            fixture.getDeclaredField("classVariable").genericType,
            fixture.getDeclaredField("classVariableArray").genericType, wildcard
        )
        val matcher: TypeMatcher = VagueType

        types.forEach { type -> assertTrue(type.typeName, matcher.matches(type)) }
    }

    @Test
    fun genericReturnTypeAcceptsVariablesClassesAndVoid() {
        val variables = TypeMatcherFixtures::class.resolve().method { name = "variable"; genericReturnType(VagueType) }
        val voidMethods = AnnotationConditionFixtures::class.resolve().method { name = "none"; genericReturnType(VagueType) }
        val stringMethods = AnnotationConditionFixtures::class.resolve().method { name = "staticValue"; genericReturnType(VagueType) }

        assertEquals(listOf(1, 2), variables.map { it.self.parameterTypes.size }.sorted())
        assertEquals(listOf("none"), voidMethods.map { it.self.name })
        assertEquals(listOf("staticValue"), stringMethods.map { it.self.name })
    }

    @Test
    fun genericFieldTypeAcceptsDifferentTypeShapes() {
        val candidates = listOf("text", "stringList", "classVariable", "classVariableArray", "stringArray", "rawList")
        val fields = TypeMatcherFixtures::class.resolve().field { name { it in candidates }; genericType(VagueType) }

        assertEquals(candidates.sorted(), fields.map { it.self.name }.sorted())
    }

    @Test
    fun genericParametersRequireOneMatcherPerPositionAndNegateWholeList() {
        val scope = TypeConditionFixtures::class.resolve().optional(silent = true)
        fun find(vararg types: TypeMatcher) = scope.method { name { it in listOf("plain", "named", "mixed", "exceptions") }; genericParameters(*types) }.map { it.self.name }.sorted()

        assertEquals(listOf("plain"), find(VagueType))
        assertEquals(listOf("mixed", "named"), find(VagueType, VagueType))
        assertEquals(emptyList<String>(), find(VagueType, VagueType, VagueType))
        assertEquals(listOf("exceptions", "plain"), scope.method {
            name { it in listOf("plain", "named", "mixed", "exceptions") }; genericParametersNot(VagueType, VagueType)
        }.map { it.self.name }.sorted())
        assertEquals(listOf("mixed", "named"), scope.method {
            genericParameters(VagueType, String::class.toTypeMatcher())
        }.map { it.self.name }.sorted())
    }

    @Test
    fun genericExceptionsRequireExactLengthIncludingEmptyDeclarations() {
        assertEquals(listOf("genericException", "plainException"), names { genericExceptionTypes(VagueType) })
        assertEquals(listOf("groups", "pairExceptions"), names { genericExceptionTypes(VagueType, VagueType) })
        assertEquals(emptyList<String>(), names { genericExceptionTypes(VagueType, VagueType, VagueType) })
        assertEquals(listOf("groups", "pairExceptions", "receiver"), names { genericExceptionTypesNot(VagueType) })
    }

    @Test
    fun typeParametersRequireExactLengthAndKeepDuplicateWildcards() {
        val scope = TypeConditionFixtures::class.resolve().optional(silent = true)
        fun find(vararg types: TypeMatcher) = scope.method { name { it.contains("TypeParam") || it == "plain" }; typeParameters(*types) }.map { it.self.name }.sorted()

        assertEquals(listOf("singleNumberTypeParam"), find(VagueType))
        assertEquals(listOf("mixedTypeParams", "pairNumberTypeParams"), find(VagueType, VagueType))
        assertEquals(emptyList<String>(), find(VagueType, VagueType, VagueType))
        assertEquals(listOf("plain", "singleNumberTypeParam"), scope.method {
            name { it.contains("TypeParam") || it == "plain" }; typeParametersNot(VagueType, VagueType)
        }.map { it.self.name }.sorted())
    }

    @Test
    fun constructorGenericParametersMatchIndependentPositions() {
        val scope = TypeMatcherFixtures::class.resolve().optional(silent = true)

        assertEquals(listOf(1), scope.constructor { genericParameters(VagueType) }.map { it.self.parameterTypes.size })
        assertEquals(listOf(2), scope.constructor { genericParameters(VagueType, VagueType) }.map { it.self.parameterTypes.size })
        assertEquals(listOf(1), scope.constructor { genericParametersNot(VagueType, VagueType) }.map { it.self.parameterTypes.size })
        assertEquals(0, scope.constructor { genericParameters(VagueType, VagueType, VagueType) }.size)
    }

    @Test
    fun constructorTypeParametersRequireExactLength() {
        val scope = TypeMatcherFixtures::class.resolve().optional(silent = true)

        assertEquals(listOf(1, 2), scope.constructor { typeParameters(VagueType) }.map { it.self.parameterTypes.size }.sorted())
        assertEquals(0, scope.constructor { typeParameters(VagueType, VagueType) }.size)
        assertEquals(0, scope.constructor { typeParametersNot(VagueType) }.size)
    }

    @Test
    fun nestedVagueArgumentsAreNotRestrictedToJavaWildcards() {
        val scope = TypeMatcherFixtures::class.resolve().optional(silent = true)
        val candidates = listOf("stringList", "integerList", "upperList", "lowerList", "anyList", "rawList", "nestedStringList", "nestedIntegerList")
        fun find(matcher: TypeMatcher) = scope.field { name { it in candidates }; genericType(matcher) }.map { it.self.name }.sorted()

        assertEquals(listOf("anyList", "integerList", "lowerList", "nestedIntegerList", "nestedStringList", "stringList", "upperList"), find(List::class.parameterizedBy(VagueType)))
        assertEquals(listOf("anyList"), find(List::class.parameterizedBy(WildcardTypeMatcher())))
        assertEquals(listOf("nestedIntegerList", "nestedStringList"), find(List::class.parameterizedBy(List::class.parameterizedBy(VagueType))))
        assertEquals(emptyList<String>(), find(List::class.parameterizedBy(VagueType, VagueType)))
    }

    @Test
    fun parameterAndExceptionWildcardsStillConsumeOnePosition() {
        val scope = TypeConditionFixtures::class.resolve().optional(silent = true)

        representations.forEach { vague ->
            assertEquals(listOf("mixed"), scope.method { name = "mixed"; parameters(vague, String::class) }.map { it.self.name })
            assertEquals(0, scope.method { name = "mixed"; parameters(vague) }.size)
            assertEquals(listOf("exceptions"), scope.method { exceptionTypes(vague, vague) }.map { it.self.name })
            assertEquals(0, scope.method { name = "exceptions"; exceptionTypes(vague) }.size)
            assertEquals(0, scope.method { name = "exceptions"; exceptionTypesNot(vague, vague) }.size)
        }
    }

    @Test
    fun fieldAnnotationWildcardsAllowExtrasButRequireConcreteTypes() {
        val scope = resolver.optional(silent = true)

        assertEquals(listOf("both", "firstOnly", "none"), scope.field { annotations(VagueType) }.map { it.self.name }.sorted())
        assertEquals(listOf("both", "firstOnly"), scope.field { annotations(AnnotationConditionFixtures.First::class, VagueType) }.map { it.self.name }.sorted())
        assertEquals(listOf("none"), scope.field { annotationsNot(AnnotationConditionFixtures.First::class, VagueType) }.map { it.self.name })
        assertEquals(listOf("firstOnly"), scope.field { annotations(AnnotationConditionFixtures.First::class) }.map { it.self.name })
        assertEquals(0, scope.field { annotationsNot(VagueType) }.size)
    }

    @Test
    fun constructorAnnotationWildcardsAllowEmptyAndAdditionalAnnotations() {
        val scope = resolver.optional(silent = true)

        assertEquals(listOf(0, 1, 2), scope.constructor { annotations(VagueType) }.map { it.self.parameterTypes.size }.sorted())
        assertEquals(listOf(0, 1), scope.constructor { annotations(AnnotationConditionFixtures.First::class, VagueType) }.map { it.self.parameterTypes.size }.sorted())
        assertEquals(listOf(2), scope.constructor { annotationsNot(AnnotationConditionFixtures.First::class, VagueType) }.map { it.self.parameterTypes.size })
        assertEquals(listOf(1), scope.constructor { annotations(AnnotationConditionFixtures.First::class) }.map { it.self.parameterTypes.size })
    }

    @Test
    fun parameterAnnotationWildcardsSupportEveryRepresentationAndEmptyPositions() {
        val scope = AnnotationConditionFixtures::class.resolve().optional(silent = true)

        representations.forEach { vague ->
            val constructors = scope.constructor {
                parameterAnnotations(setOf(AnnotationConditionFixtures.First::class, vague), setOf(vague), setOf(AnnotationConditionFixtures.Second::class, vague))
            }
            assertEquals(listOf(3), constructors.map { it.self.parameterTypes.size })
            assertEquals(listOf("annotatedParameters"), scope.method {
                name = "annotatedParameters"; parameterAnnotations(setOf(AnnotationConditionFixtures.First::class, vague), setOf(vague))
            }.map { it.self.name })
            assertEquals(listOf(0), scope.constructor {
                parameterAnnotationsNot(setOf(vague), setOf(vague), setOf(vague))
            }.map { it.self.parameterTypes.size })
        }
    }

    @Test
    fun parameterAnnotationGroupsKeepCountPositionAndEmptySetRequirements() {
        val scope = AnnotationConditionFixtures::class.resolve().optional(silent = true)
        fun find(vararg groups: Set<Any>) = scope.constructor { parameterAnnotations(*groups) }.map { it.self.parameterTypes.size }

        assertEquals(listOf(3), find(setOf(AnnotationConditionFixtures.First::class, VagueType), emptySet(), setOf(VagueType)))
        assertEquals(emptyList<Int>(), find(setOf(VagueType), setOf(AnnotationConditionFixtures.First::class, VagueType), setOf(VagueType)))
        assertEquals(emptyList<Int>(), find(setOf(VagueType), emptySet(), emptySet()))
        assertEquals(emptyList<Int>(), find(setOf(VagueType)))
        assertEquals(emptyList<Int>(), find(setOf(VagueType), setOf(VagueType), setOf(VagueType), setOf(VagueType)))
        assertEquals(listOf(0, 3), scope.constructor {
            parameterAnnotationsNot(setOf(VagueType), setOf(AnnotationConditionFixtures.First::class, VagueType), setOf(VagueType))
        }.map { it.self.parameterTypes.size }.sorted())
    }

    @Test
    fun annotatedReturnWildcardsMatchSubsetsAndEmptyAnnotationSets() {
        val scope = AnnotationConditionFixtures::class.resolve().optional(silent = true)

        representations.forEach { vague ->
            assertEquals(listOf("annotatedReturn", "none"), scope.method {
                name { it in listOf("annotatedReturn", "none") }; annotatedReturnType(vague)
            }.map { it.self.name }.sorted())
            assertEquals(listOf("annotatedReturn"), scope.method { annotatedReturnType(AnnotationConditionFixtures.FirstType::class, vague) }.map { it.self.name })
            assertEquals(listOf("none"), scope.method {
                name { it in listOf("annotatedReturn", "none") }; annotatedReturnTypeNot(AnnotationConditionFixtures.FirstType::class, vague)
            }.map { it.self.name })
            assertEquals(0, scope.method { annotatedReturnTypeNot(vague) }.size)
        }
    }

    @Test
    fun annotatedReceiverWildcardsTreatAbsentReceiversAsEmpty() {
        val scope = AnnotationConditionFixtures::class.resolve().optional(silent = true)

        representations.forEach { vague ->
            assertEquals(listOf("receiver"), names { annotatedReceiverType(AnnotationConditionFixtures.FirstType::class, vague) })
            assertEquals(emptyList<String>(), names { name = "receiver"; annotatedReceiverTypeNot(AnnotationConditionFixtures.FirstType::class, vague) })
            assertEquals(listOf("staticValue"), scope.method { name = "staticValue"; annotatedReceiverType(vague) }.map { it.self.name })
            assertEquals(0, scope.method { name = "staticValue"; annotatedReceiverType(AnnotationConditionFixtures.FirstType::class, vague) }.size)
            assertEquals(0, scope.method { name = "staticValue"; annotatedReceiverTypeNot(vague) }.size)
            assertEquals(listOf(0, 1, 2), resolver.constructor { annotatedReceiverType(vague) }.map { it.self.parameterTypes.size }.sorted())
        }
    }

    @Test
    fun annotatedParameterGroupsKeepEmptyPositionsAndExactOuterLength() {
        representations.forEach { vague ->
            assertEquals(listOf("groups"), names {
                annotatedParameterTypes(setOf(AnnotationConditionFixtures.FirstType::class, vague), emptySet(), setOf(vague))
            })
            assertEquals(emptyList<String>(), names { name = "groups"; annotatedParameterTypesNot(setOf(vague), setOf(vague), setOf(vague)) })
        }
        assertEquals(emptyList<String>(), names { annotatedParameterTypes(setOf(VagueType), setOf(AnnotationConditionFixtures.FirstType::class, VagueType), setOf(VagueType)) })
        assertEquals(emptyList<String>(), names { annotatedParameterTypes(setOf(VagueType), emptySet(), emptySet()) })
        assertEquals(emptyList<String>(), names { name = "groups"; annotatedParameterTypes(setOf(VagueType)) })
        assertEquals(emptyList<String>(), names { annotatedParameterTypes(setOf(VagueType), setOf(VagueType), setOf(VagueType), setOf(VagueType)) })
        assertEquals(listOf("groups"), names { name = "groups"; annotatedParameterTypesNot(setOf(VagueType)) })
    }

    @Test
    fun annotatedExceptionGroupsMatchSubsetsInDeclarationOrder() {
        representations.forEach { vague ->
            assertEquals(listOf("groups"), names { annotatedExceptionTypes(setOf(AnnotationConditionFixtures.FirstType::class, vague), setOf(vague)) })
            assertEquals(emptyList<String>(), names { name = "groups"; annotatedExceptionTypesNot(setOf(vague), setOf(vague)) })
        }
        assertEquals(emptyList<String>(), names { annotatedExceptionTypes(setOf(VagueType), setOf(AnnotationConditionFixtures.FirstType::class, VagueType)) })
        assertEquals(emptyList<String>(), names { name = "groups"; annotatedExceptionTypes(setOf(VagueType), emptySet()) })
        assertEquals(emptyList<String>(), names { name = "groups"; annotatedExceptionTypes(setOf(VagueType)) })
        assertEquals(emptyList<String>(), names { annotatedExceptionTypes(setOf(VagueType), setOf(VagueType), setOf(VagueType)) })
        assertEquals(listOf("groups"), names { name = "groups"; annotatedExceptionTypesNot(setOf(VagueType)) })
        assertEquals(listOf("genericException", "plainException"), names { annotatedExceptionTypes(setOf(VagueType)) })
        assertEquals(emptyList<String>(), names { name = "receiver"; annotatedExceptionTypes(setOf(VagueType)) })
    }

    @Test
    fun duplicateAnnotationWildcardsDoNotRequireAdditionalAnnotations() {
        val scope = AnnotationConditionFixtures::class.resolve().optional(silent = true)
        val wildcards = representations.toTypedArray()

        assertEquals(listOf("both", "firstOnly", "none"), scope.method {
            name { it in listOf("both", "firstOnly", "none") }; annotations(*wildcards, VagueType)
        }.map { it.self.name }.sorted())
        assertEquals(listOf("annotatedReturn"), scope.method {
            annotatedReturnType(AnnotationConditionFixtures.FirstType::class, *wildcards, VagueType)
        }.map { it.self.name })
        assertEquals(listOf(3), scope.constructor {
            parameterAnnotations(setOf(AnnotationConditionFixtures.First::class, *wildcards), wildcards.toSet(), setOf(*wildcards))
        }.map { it.self.parameterTypes.size })
    }
}