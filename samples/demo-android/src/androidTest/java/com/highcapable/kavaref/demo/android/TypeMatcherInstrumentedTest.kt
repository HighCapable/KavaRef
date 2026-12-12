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
@file:Suppress("RedundantSamConstructor")

package com.highcapable.kavaref.demo.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.matcher.ExactTypeMatcher
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.parameterizedBy
import com.highcapable.kavaref.condition.matcher.extension.toTypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.typeVar
import com.highcapable.kavaref.condition.matcher.extension.withOwner
import com.highcapable.kavaref.extension.TypeRef
import com.highcapable.kavaref.extension.typeRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.Serializable
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type

/**
 * Type matchers distinguish generic owners, variable constraints, exact types, and nested predicates.
 */
@RunWith(AndroidJUnit4::class)
class TypeMatcherInstrumentedTest {

    private val resolver = TypeMatcherFixtures::class.resolve()

    private val ownerFields = listOf("ownerString", "ownerLong", "ownerOtherArgument", "rawInner")

    private val variableFields = listOf(
        "classVariable", "numberVariable", "multipleVariable", "comparableFirstVariable", "serializableFirstVariable", "recursiveVariable"
    )

    private fun fields(names: List<String>, matcher: TypeMatcher) =
        resolver.optional(silent = true).field { name { it in names }; genericType(matcher) }.map { it.self.name }.sorted()

    private fun fieldType(name: String) = TypeMatcherFixtures::class.java.getDeclaredField(name).genericType

    private fun <T> variableReference() = object : TypeRef<T>() {}

    private fun <T> otherVariableReference() = object : TypeRef<T>() {}

    @Test
    fun parameterizedMatcherWithoutOwnerConstraintAcceptsDifferentOwners() {
        val matcher = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher())

        assertEquals(listOf("ownerLong", "ownerString"), fields(ownerFields, matcher))
    }

    @Test
    fun ownerMatcherDistinguishesEnclosingArguments() {
        val matcher = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher())
        val stringOwner = TypeMatcherFixtures.Outer::class.parameterizedBy(String::class.toTypeMatcher())
        val longOwner = TypeMatcherFixtures.Outer::class.parameterizedBy(Long::class.javaObjectType.toTypeMatcher())

        assertEquals(listOf("ownerString"), fields(ownerFields, matcher.withOwner(stringOwner)))
        assertEquals(listOf("ownerLong"), fields(ownerFields, matcher.withOwner(longOwner)))
    }

    @Test
    fun nullOwnerRequiresAbsentOwner() {
        val listMatcher = List::class.parameterizedBy(String::class.toTypeMatcher())
        val innerMatcher = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher())

        assertEquals(listOf("stringList"), fields(listOf("stringList", "integerList", "rawList"), listMatcher.withOwner(null)))
        assertEquals(emptyList<String>(), fields(ownerFields, innerMatcher.withOwner(null)))
    }

    @Test
    fun ownerPredicateRequiresAnExistingOwner() {
        val anyOwner = TypeMatcher { true }
        val listMatcher = List::class.parameterizedBy(String::class.toTypeMatcher())
        val innerMatcher = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher())

        assertEquals(emptyList<String>(), fields(listOf("stringList"), listMatcher.withOwner(anyOwner)))
        assertEquals(listOf("ownerLong", "ownerString"), fields(ownerFields, innerMatcher.withOwner(anyOwner)))
    }

    @Test
    fun ownerConstraintStillRequiresRawTypeAndArguments() {
        val owner = TypeMatcherFixtures.Outer::class.parameterizedBy(String::class.toTypeMatcher())
        val wrongRawType = List::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher()).withOwner(owner)
        val wrongArgument = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(String::class.toTypeMatcher()).withOwner(owner)
        val wrongCount = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy().withOwner(owner)
        val matcher = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher()).withOwner(owner)

        assertEquals(emptyList<String>(), fields(ownerFields, wrongRawType))
        assertEquals(emptyList<String>(), fields(ownerFields, wrongArgument))
        assertEquals(emptyList<String>(), fields(ownerFields, wrongCount))
        assertFalse(matcher.matches(fieldType("rawInner")))
    }

    @Test
    fun nestedOwnerMatchersCheckEveryEnclosingLevel() {
        val owner = (fieldType("nestedOwnerString") as ParameterizedType).ownerType as? ParameterizedType
        assumeTrue(
            "Native reflection must retain the intermediate generic owner.",
            owner?.rawType == TypeMatcherFixtures.Outer.Inner::class.java
        )
        val outer = TypeMatcherFixtures.Outer::class.parameterizedBy(String::class.toTypeMatcher())
        val inner = TypeMatcherFixtures.Outer.Inner::class.parameterizedBy(Int::class.javaObjectType.toTypeMatcher()).withOwner(outer)
        val matcher = TypeMatcherFixtures.Outer.Inner.Leaf::class.parameterizedBy(Double::class.javaObjectType.toTypeMatcher()).withOwner(inner)
        val candidates = listOf("nestedOwnerString", "nestedOwnerLong", "nestedOwnerOtherArgument")

        assertEquals(listOf("nestedOwnerString"), fields(candidates, matcher))
    }

    @Test
    fun variableNamesCanBeUnrestrictedOrMatchedAlone() {
        val unrestricted = typeVar()
        val named = typeVar("U")

        assertEquals(variableFields.sorted(), fields(variableFields, unrestricted))
        assertEquals(listOf("numberVariable"), fields(variableFields, named))
        assertEquals(emptyList<String>(), fields(variableFields, typeVar("Missing")))
    }

    @Test
    fun variableBoundsCanBeMatchedWithoutAName() {
        val matcher = typeVar(bounds = listOf(Number::class.toTypeMatcher()))

        assertEquals(listOf("numberVariable"), fields(variableFields, matcher))
    }

    @Test
    fun variableBoundsRequireTheExactCount() {
        val number = Number::class.toTypeMatcher()
        val comparable = Comparable::class.parameterizedBy(typeVar("V"))

        assertEquals(listOf("multipleVariable"), fields(variableFields, typeVar(bounds = listOf(number, comparable))))
        assertEquals(emptyList<String>(), fields(listOf("multipleVariable"), typeVar(bounds = listOf(number))))
        assertEquals(emptyList<String>(), fields(listOf("multipleVariable"), typeVar(bounds = listOf(number, comparable, number))))
    }

    @Test
    fun variableBoundsKeepDeclarationOrder() {
        val comparable = Comparable::class.parameterizedBy(typeVar())
        val serializable = Serializable::class.toTypeMatcher()
        val candidates = listOf("comparableFirstVariable", "serializableFirstVariable")

        assertEquals(listOf("comparableFirstVariable"), fields(candidates, typeVar(bounds = listOf(comparable, serializable))))
        assertEquals(listOf("serializableFirstVariable"), fields(candidates, typeVar(bounds = listOf(serializable, comparable))))
    }

    @Test
    fun implicitObjectBoundIsNotAnEmptyBoundList() {
        val candidates = listOf("classVariable", "numberVariable")

        assertEquals(listOf("classVariable", "numberVariable"), fields(candidates, typeVar(bounds = null)))
        assertEquals(listOf("classVariable"), fields(candidates, typeVar(bounds = listOf(Any::class.toTypeMatcher()))))
        assertEquals(emptyList<String>(), fields(candidates, typeVar(bounds = emptyList())))
    }

    @Test
    fun classDeclarationConstraintDistinguishesSameNamedVariables() {
        val matcher = typeVar(declaration = TypeMatcherFixtures::class.java)
        val other = TypeMatcherFixtures.OtherVariables::class.java.getDeclaredField("value").genericType

        assertEquals(variableFields.sorted(), fields(variableFields, matcher))
        assertFalse(matcher.matches(other))
        assertTrue(typeVar("T").matches(other))
    }

    @Test
    fun methodDeclarationConstraintDistinguishesOverloadsAndClassVariables() {
        val declaration = TypeMatcherFixtures::class.java.getDeclaredMethod("variable", Any::class.java)
        val overload = TypeMatcherFixtures::class.java.getDeclaredMethod("variable", Any::class.java, Int::class.javaPrimitiveType)
        val matcher = typeVar(declaration = declaration)
        val methods = resolver.method { name = "variable"; typeParameters(matcher) }

        assertEquals(listOf(1), methods.map { it.self.parameterTypes.size })
        assertTrue(matcher.matches(declaration.genericReturnType))
        assertFalse(matcher.matches(overload.genericReturnType))
        assertFalse(matcher.matches(fieldType("classVariable")))
    }

    @Test
    fun constructorDeclarationConstraintDistinguishesOverloadsAndMethods() {
        val declaration = TypeMatcherFixtures::class.java.getDeclaredConstructor(Any::class.java)
        val overload = TypeMatcherFixtures::class.java.getDeclaredConstructor(Any::class.java, Int::class.javaPrimitiveType)
        val method = TypeMatcherFixtures::class.java.getDeclaredMethod("variable", Any::class.java)
        val matcher = typeVar(declaration = declaration)
        val constructors = resolver.constructor { typeParameters(matcher) }

        assertEquals(listOf(1), constructors.map { it.self.parameterTypes.size })
        assertFalse(matcher.matches(overload.typeParameters.single()))
        assertFalse(matcher.matches(method.typeParameters.single()))
        assertFalse(matcher.matches(fieldType("classVariable")))
    }

    @Test
    fun variableConstraintsAreCombinedWithAnd() {
        val declaration = TypeMatcherFixtures::class.java
        val numberBounds = listOf(Number::class.toTypeMatcher())
        val otherDeclaration = TypeMatcherFixtures.OtherVariables::class.java

        assertEquals(listOf("numberVariable"), fields(variableFields, typeVar("U", numberBounds, declaration)))
        assertEquals(emptyList<String>(), fields(variableFields, typeVar("T", numberBounds, declaration)))
        assertEquals(emptyList<String>(), fields(variableFields, typeVar("U", emptyList(), declaration)))
        assertEquals(emptyList<String>(), fields(variableFields, typeVar("U", numberBounds, otherDeclaration)))
    }

    @Test
    fun recursiveBoundCanBeMatchedWithAFiniteVariableConstraint() {
        val matcher = typeVar(
            name = "R",
            bounds = listOf(Comparable::class.parameterizedBy(typeVar("R", declaration = TypeMatcherFixtures::class.java)))
        )
        val wrongName = typeVar(name = "R", bounds = listOf(Comparable::class.parameterizedBy(typeVar("T"))))

        assertEquals(listOf("recursiveVariable"), fields(variableFields, matcher))
        assertEquals(emptyList<String>(), fields(variableFields, wrongName))
    }

    @Test
    fun unconstrainedVariableMatcherRejectsOtherTypeKinds() {
        val candidates = listOf("text", "stringList", "anyList", "stringListArray", "rawList")
        val wildcard = (fieldType("anyList") as ParameterizedType).actualTypeArguments.single()
        val matcher = typeVar()

        assertEquals(emptyList<String>(), fields(candidates, matcher))
        assertFalse(matcher.matches(wildcard))
    }

    @Test
    fun exactNativeTypeMatchesEquivalentSignaturesRatherThanErasure() {
        val matcher = ExactTypeMatcher(fieldType("stringList"))
        val candidates = listOf("stringList", "integerList", "rawList", "upperList")
        val equivalent = typeRef<MutableList<String>>().type

        assertEquals(listOf("stringList"), fields(candidates, matcher))
        assertTrue(matcher.matches(equivalent))
        assertEquals(listOf("stringList"), fields(candidates, equivalent.toTypeMatcher()))
    }

    @Test
    fun exactTypeRefPreservesEnclosingOwnerArguments() {
        val type = typeRef<TypeMatcherFixtures.Outer<String>.Inner<Int>>().type
        val candidates = listOf("ownerString", "ownerLong", "ownerOtherArgument", "rawInner")

        assertEquals(listOf("ownerString"), fields(candidates, type.toTypeMatcher()))
        assertEquals(listOf("ownerString"), fields(candidates, ExactTypeMatcher(type)))
    }

    @Test
    fun exactWildcardTypesDistinguishUpperLowerAndUnboundedArguments() {
        val candidates = listOf("upperList", "lowerList", "anyList", "stringList")
        val upper = fieldType("upperList")
        val lower = typeRef<MutableList<in Number>>().type
        val unbounded = typeRef<MutableList<*>>().type

        assertEquals(listOf("upperList"), fields(candidates, upper.toTypeMatcher()))
        assertEquals(listOf("lowerList"), fields(candidates, ExactTypeMatcher(lower)))
        assertEquals(listOf("anyList"), fields(candidates, unbounded.toTypeMatcher()))
    }

    @Test
    fun exactTypesPreserveArrayComponentsAndDimensions() {
        val candidates = listOf("stringListArray", "integerListArray", "stringArray", "stringList")
        val type = typeRef<Array<MutableList<String>>>().type
        val variableArray = fieldType("classVariableArray")
        val stringArray: Type = Array<String>::class.java

        assertEquals(listOf("stringListArray"), fields(candidates, type.toTypeMatcher()))
        assertEquals(listOf("stringListArray"), fields(candidates, ExactTypeMatcher(fieldType("stringListArray"))))
        assertEquals(listOf("stringArray"), fields(candidates, stringArray.toTypeMatcher()))
        assertFalse(type.toTypeMatcher().matches(typeRef<Array<Array<MutableList<String>>>>().type))
        assertEquals(listOf("classVariableArray"), fields(listOf("classVariableArray", "numberVariableArray"), variableArray.toTypeMatcher()))
    }

    @Test
    fun exactTypeVariablesKeepTheirDeclarationIdentity() {
        val classVariable = fieldType("classVariable")
        val method = TypeMatcherFixtures::class.java.getDeclaredMethod("variable", Any::class.java)
        val overload = TypeMatcherFixtures::class.java.getDeclaredMethod("variable", Any::class.java, Int::class.javaPrimitiveType)
        val constructor = TypeMatcherFixtures::class.java.getDeclaredConstructor(Any::class.java)
        val matcher = classVariable.toTypeMatcher()
        val methodMatcher = ExactTypeMatcher(method.typeParameters.single())

        assertEquals(listOf("classVariable"), fields(variableFields, matcher))
        assertTrue(methodMatcher.matches(method.genericReturnType))
        assertFalse(matcher.matches(method.genericReturnType))
        assertFalse(methodMatcher.matches(overload.genericReturnType))
        assertFalse(methodMatcher.matches(constructor.typeParameters.single()))
    }

    @Test
    fun exactTypeRefVariablesKeepTheCapturingDeclaration() {
        val first = variableReference<String>().type
        val sameDeclaration = variableReference<Int>().type
        val otherDeclaration = otherVariableReference<String>().type
        val matcher = first.toTypeMatcher()

        assertTrue(matcher.matches(sameDeclaration))
        assertFalse(matcher.matches(otherDeclaration))
        assertFalse(matcher.matches(String::class.java))
    }

    @Test
    fun nestedLambdaMatcherAcceptsAndRejectsGenericArguments() {
        val stringArgument = TypeMatcher { it == String::class.java }
        val matcher = List::class.parameterizedBy(List::class.parameterizedBy(stringArgument))
        val rejected = List::class.parameterizedBy(List::class.parameterizedBy(TypeMatcher { false }))
        val candidates = listOf("nestedStringList", "nestedIntegerList", "stringList")

        assertEquals(listOf("nestedStringList"), fields(candidates, matcher))
        assertEquals(emptyList<String>(), fields(candidates, rejected))
    }
}