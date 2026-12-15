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
@file:Suppress("RECEIVER_NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")

package com.highcapable.kavaref.demo.android

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.highcapable.kavaref.KavaRef
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.extension.mergeWith
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.runtime.KavaRefRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type

/**
 * Runtime condition failures reject affected members and appear in lookup diagnostics and optional logs.
 */
@RunWith(AndroidJUnit4::class)
class RuntimeConditionInstrumentedTest {

    private val resolver = RuntimeConditionFixtures::class.resolve()

    @Test
    fun genericStringPredicatesReadNativeMemberSignatures() {
        val field = RuntimeConditionFixtures::class.java.getDeclaredField("items")
        val method = TypeMatcherFixtures::class.java.getDeclaredMethod("variable", Any::class.java)
        val constructor = TypeMatcherFixtures::class.java.getDeclaredConstructor(Any::class.java, Int::class.javaPrimitiveType)
        val target = TypeMatcherFixtures::class.resolve()

        assertEquals(field, resolver.field { genericString { it == field.toGenericString() } }.single().self)
        assertEquals(method, target.method { genericString { it == method.toGenericString() } }.single().self)
        assertEquals(constructor, target.constructor { genericString { it == constructor.toGenericString() } }.single().self)
    }

    @Test
    fun genericStringPredicatesCombineWithFixedSignaturesAcrossCopiesAndMerges() {
        val signature = RuntimeConditionFixtures::class.java.getDeclaredMethod("staticValue").toGenericString()
        val original = MethodCondition<RuntimeConditionFixtures>().genericString(signature).genericString { "instanceValue" in it }
        val merged = original.copy()
        merged mergeWith MethodCondition<RuntimeConditionFixtures>().genericString { "staticValue" in it }

        assertEquals(listOf("staticValue"), resolver.method(merged).map { it.self.name })
        assertTrue(resolver.optional(silent = true).method(original.copy()).isEmpty())
    }

    @Test
    fun genericStringPredicateFailuresRejectCandidatesAndReportTheCause() {
        val failure = assertThrows(NoSuchFieldException::class.java) {
            resolver.field { name = "items"; genericString { error("signature failed") } }
        }

        assertTrue(failure.message.orEmpty().contains("signature failed"))
        assertTrue(resolver.optional(silent = true).constructor { genericString { error("signature failed") } }.isEmpty())
    }

    @Test
    fun conditionExceptionIsNotMatched() {
        val typeMatched = resolver.field { type { it.componentType.name == "java.lang.String" } }.map { it.self.name }
        val genericMatched = resolver.field { genericType { (it as ParameterizedType).rawType == List::class.java } }.map { it.self.name }
        assertEquals(listOf("names"), typeMatched)
        assertEquals(listOf("items"), genericMatched)
    }

    @Test
    fun conditionExceptionsAreReportedWhenNotOptional() {
        val exception = assertThrows(NoSuchMethodException::class.java) {
            resolver.method {
                modifiers { if (Modifiers.STATIC in it) error("static") else true }
                returnType { it.componentType.name == "x" }
            }
        }
        val message = exception.message.orEmpty()
        val fixture = RuntimeConditionFixtures::class.java
        val heading = "\n\n[!] Exceptions thrown by runtime conditions:\n"
        assertTrue(message, message.contains(heading))
        val failures = message.substringAfter(heading).substringBefore("\nIf you want to ignore")
        val groups = failures.split("\n  [returnTypeCondition]\n")
        assertEquals(message, 2, groups.size)

        val staticMethod = fixture.getDeclaredMethod("staticValue")
        assertTrue(message, groups.first().startsWith("  [modifiersCondition]\n    - $staticMethod\n      java.lang.IllegalStateException: static\n      \tat "))
        assertEquals(1, groups.first().lines().count { it.startsWith("    - ") })
        val returnFailures = groups.last().lines()
        assertEquals(2, returnFailures.count { it.startsWith("    - ") })
        for (name in listOf("instanceValue", "privateValue")) {
            val member = "    - ${fixture.getDeclaredMethod(name)}"
            val index = returnFailures.indexOf(member)
            assertTrue(message, index >= 0)
            assertTrue(message, returnFailures[index + 1].startsWith("      java.lang.NullPointerException"))
            assertTrue(message, returnFailures[index + 2].startsWith("      \tat "))
        }
    }

    @Test
    fun conditionExceptionsAreLoggedWhenOptional() {
        val cause = IllegalArgumentException("cause")
        val failure = IllegalStateException("failed", cause)
        val condition: MethodCondition<RuntimeConditionFixtures>.() -> Unit = {
            name = "instanceValue"
            returnType { throw failure }
        }
        val exception = assertThrows(NoSuchMethodException::class.java) { resolver.method(condition) }
        val [warning, throwable] = captureLogs { resolver.optional().method(condition) }.single()

        assertEquals(exception.message.orEmpty().substringBefore("\nIf you want to ignore"), warning)
        assertTrue(warning, warning.contains("\n  returnTypeCondition: [!] (Runtime Condition)\n\nSuggestion: "))
        assertTrue(warning, warning.contains("\n      Caused by: java.lang.IllegalArgumentException: cause\n"))
        assertNull(throwable)
        assertTrue(captureLogs { resolver.optional(silent = true).method(condition) }.isEmpty())
    }

    @Test
    fun silentMissesMatchTypesWithoutDescribingThem() {
        val matchedTypes = mutableListOf<Type>()
        var descriptions = 0
        val matcher = object : TypeMatcher {
            override fun matches(type: Type): Boolean {
                matchedTypes += type
                return false
            }

            override fun toString(): String {
                descriptions++
                return "unmatched type"
            }
        }

        val logs = captureLogs {
            val scope = RuntimeConditionFixtures::class.resolve().optional(silent = true)
            assertTrue(scope.method { name = "instanceValue"; genericReturnType(matcher) }.isEmpty())
            assertTrue(scope.field { name = "items"; genericType(matcher) }.isEmpty())
            assertTrue(HandlerFixtures.Target::class.resolve().optional(silent = true).constructor {
                parameterCount = 1
                genericParameters(matcher)
            }.isEmpty())
        }

        assertEquals(listOf(String::class.java, RuntimeConditionFixtures::class.java.getDeclaredField("items").genericType, String::class.java), matchedTypes)
        assertEquals(0, descriptions)
        assertTrue(logs.isEmpty())
    }

    @Test
    fun runtimeConditionStatesAreMarked() {
        val exception = assertThrows(NoSuchMethodException::class.java) {
            resolver.method {
                name = "instanceValue"
                modifiers { true }
                returnType { it.componentType.name == "x" }
                genericReturnType { it is ParameterizedType }
            }
        }
        val message = exception.message.orEmpty()
        val rows = message.lines()
        assertTrue(message, "  modifiersCondition: (Runtime Condition)" in rows)
        assertTrue(message, "  returnTypeCondition: [!] (Runtime Condition)" in rows)
        assertTrue(message, "  genericReturnTypeCondition: [-] (Runtime Condition)" in rows)
    }

    /** Capture the warning logs of KavaRef during [block], then restore the previous logger. */
    private fun captureLogs(block: () -> Unit): List<Pair<String, Throwable?>> {
        val logger = KavaRefRuntime::class.resolve().firstField { name = "logger" }
        val previous = logger.get()
        val logs = mutableListOf<Pair<String, Throwable?>>()
        KavaRef.setLogger(object : KavaRefRuntime.Logger {
            override val tag = "Capture"
            override fun debug(msg: Any?, throwable: Throwable?) = Unit
            override fun info(msg: Any?, throwable: Throwable?) = Unit
            override fun warn(msg: Any?, throwable: Throwable?) { logs += msg.toString() to throwable }
            override fun error(msg: Any?, throwable: Throwable?) = Unit
        })
        try {
            block()
        } finally {
            logger.set(previous)
        }
        return logs
    }
}