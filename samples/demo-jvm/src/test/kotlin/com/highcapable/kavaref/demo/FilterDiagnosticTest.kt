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
 * This file is created by fankes on 2026/12/15.
 */
package com.highcapable.kavaref.demo

import com.highcapable.kavaref.KavaRef
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.runtime.KavaRefRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.lang.reflect.Type

/**
 * Filter summaries describe final results, short-circuit rejections and runtime failures per resolution.
 */
class FilterDiagnosticTest {

    private fun captureLogs(level: KavaRefRuntime.LogLevel = KavaRefRuntime.LogLevel.DEBUG, block: () -> Unit): String {
        val previousOutput = System.err
        val previousLevel = KavaRef.logLevel
        val output = ByteArrayOutputStream()
        val stream = PrintStream(output)
        try {
            System.setErr(stream)
            KavaRef.logLevel = level
            block()
            return output.toString()
        } finally {
            KavaRef.logLevel = previousLevel
            System.setErr(previousOutput)
            stream.close()
        }
    }

    private fun String.summary() = lines().single { it.contains("[FILTER] Filter(") }

    @Test
    fun candidatesAreCountedOnlyAtTheirFirstRejection() {
        var calls = 0
        val logs = captureLogs {
            val results = RuntimeConditionFixtures::class.resolve().optional().method {
                name = "instanceValue"
                returnType { calls++; false }
            }
            assertTrue(results.isEmpty())
        }

        assertEquals(1, calls)
        val summary = logs.summary()
        assertTrue(logs, summary.contains("kind=method"))
        assertTrue(logs, summary.contains("-> matched 0/3 []"))
        val missed = summary.substringAfter("missed={").substringBefore('}').split(", ").toSet()
        assertEquals(setOf("name=2", "returnTypeCondition=1"), missed)
        assertTrue(logs, summary.contains("errors={}"))
    }

    @Test
    fun successfulResolutionsKeepRuntimeExceptionDetailsSeparateFromMisses() {
        var calls = 0
        val logs = captureLogs {
            val results = RuntimeConditionFixtures::class.resolve().method {
                name {
                    calls++
                    if (it == "staticValue") error("filter failure")
                    true
                }
            }
            assertEquals(setOf("instanceValue", "privateValue"), results.map { it.self.name }.toSet())
        }

        assertEquals(3, calls)
        val summary = logs.summary()
        assertTrue(logs, summary.contains("-> matched 2/3"))
        assertTrue(logs, summary.contains("missed={}, errors={nameCondition=1}"))
        assertTrue(logs, summary.contains("RuntimeConditionFixtures.instanceValue()"))
        assertTrue(logs, summary.contains("RuntimeConditionFixtures.privateValue()"))
        assertTrue(logs, logs.contains("[FILTER] [ERROR] nameCondition:"))
        assertTrue(logs, logs.contains("java.lang.IllegalStateException: filter failure\n\tat "))
    }

    @Test
    fun hierarchySearchUsesOneSummaryAndSeparatesClassRejections() {
        val visited = mutableListOf<Class<*>>()
        val child = SuperclassFixtures.Child::class.java
        val parent = SuperclassFixtures.Parent::class.java
        val logs = captureLogs {
            val result = child.resolve().firstMethod {
                name = "onlyInParent"
                superclass(interfaces = true) {
                    visited += it
                    it != child
                }
            }
            assertEquals(parent.getDeclaredMethod("onlyInParent"), result.self)
        }

        assertEquals(listOf(child, parent), visited)
        val summary = logs.summary()
        assertTrue(logs, summary.contains("scope=${child.name}"))
        assertTrue(logs, summary.contains("visited=[${child.name}, ${parent.name}]"))
        assertTrue(logs, summary.contains("-> matched 1/2"))
        assertTrue(logs, summary.contains("missed={name=1}, errors={}, classMissed={superclassFilter=1}"))
    }

    @Test
    fun rejectedClassesDoNotCountAsRejectedMembers() {
        val child = SuperclassFixtures.Child::class.java
        val parent = SuperclassFixtures.Parent::class.java
        val logs = captureLogs {
            val result = child.resolve().firstMethod {
                name = "onlyInParent"
                superclass {
                    if (it == child) error("class failure")
                    true
                }
            }
            assertEquals(parent.getDeclaredMethod("onlyInParent"), result.self)
        }

        val summary = logs.summary()
        assertTrue(logs, summary.contains("-> matched 1/2"))
        assertTrue(logs, summary.contains("missed={name=1}, errors={}, classErrors={superclassFilter=1}"))
        assertTrue(logs, logs.contains("java.lang.IllegalStateException: class failure"))
    }

    @Test
    fun emptySearchAndFailedRequiredSearchHaveSummaries() {
        val emptyLogs = captureLogs {
            assertTrue(SuperclassFixtures.Child::class.resolve().optional().method { name = "missing" }.isEmpty())
        }
        assertTrue(emptyLogs, emptyLogs.summary().contains("-> matched 0/0 [], missed={}, errors={}"))

        val missingLogs = captureLogs {
            val failure = assertThrows(NoSuchMethodException::class.java) {
                RuntimeConditionFixtures::class.resolve().method { name = "missing" }
            }
            assertTrue(failure.message.orEmpty().contains("name: missing"))
        }
        assertTrue(missingLogs, missingLogs.summary().contains("-> matched 0/3 [], missed={name=3}, errors={}"))
    }

    @Test
    fun fieldConstructorAndRepeatedResolutionsHaveIndependentSummaries() {
        val logs = captureLogs {
            repeat(2) {
                assertEquals("count", RuntimeConditionFixtures::class.resolve().firstField { name = "count" }.self.name)
            }
            assertEquals(1, ResolverFixtures::class.resolve().firstConstructor { emptyParameters() }.create().number)
        }

        val summaries = logs.lines().filter { it.contains("[FILTER] Filter(") }
        assertEquals(3, summaries.size)
        assertEquals(summaries[0], summaries[1])
        assertTrue(logs, summaries[0].contains("kind=field"))
        assertTrue(logs, summaries[0].contains("-> matched 1/3"))
        assertTrue(logs, summaries[2].contains("kind=constructor"))
        assertTrue(logs, summaries[2].contains("-> matched 1/1"))
    }

    @Test
    fun interfaceCandidatesAccumulateUntilTheFirstMatchingClass() {
        val api = SuperclassFixtures.Api::class.java
        val base = SuperclassFixtures.BaseApi::class.java
        val logs = captureLogs {
            val result = api.resolve().firstMethod {
                name = "baseDefault"
                superclass(interfaces = true)
            }
            assertEquals(base.getDeclaredMethod("baseDefault"), result.self)
        }

        val summary = logs.summary()
        assertTrue(logs, summary.contains("visited=[${api.name}, ${base.name}]"))
        assertTrue(logs, summary.contains("-> matched 1/6"))
        assertTrue(logs, summary.contains("missed={name=5}, errors={}"))
    }

    @Test
    fun overloadsRemainDistinguishableInTheFinalMatches() {
        val logs = captureLogs {
            val results = JavaApiFixtures::class.resolve().constructor {}
            assertEquals(2, results.size)
        }

        val summary = logs.summary()
        assertTrue(logs, summary.contains("-> matched 2/2"))
        assertTrue(logs, summary.contains("JavaApiFixtures()"))
        assertTrue(logs, summary.contains("JavaApiFixtures(java.lang.String)"))
        assertTrue(logs, summary.contains("missed={}, errors={}"))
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
        assertEquals("", logs)
    }

    @Test
    fun nonDebugAndSilentResolutionsKeepTheirResultsWithoutFilterLogs() {
        val warningLogs = captureLogs(KavaRefRuntime.LogLevel.WARN) {
            assertEquals("staticValue", ResolverFixtures::class.resolve().firstMethod { name = "staticValue" }.self.name)
        }
        assertFalse(warningLogs, warningLogs.contains("[FILTER]"))

        val silentLogs = captureLogs {
            val resolver = ResolverFixtures::class.resolve().optional(silent = true)
            assertEquals("staticValue", resolver.firstMethod { name = "staticValue" }.self.name)
            assertTrue(resolver.method { name { error("silent failure") } }.isEmpty())
        }
        assertEquals("", silentLogs)
    }
}