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
 * This file is created by fankes on 2026/12/1.
 */
package com.highcapable.kavaref.demo

import com.highcapable.kavaref.KavaRef
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.kavaref.condition.type.VagueType
import com.highcapable.kavaref.runtime.KavaRefRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.PrintStream

/**
 * Lookup diagnostics and logs display primitive, empty and nested array contents.
 */
class ArrayDiagnosticTest {

    private fun diagnostic(value: Any): String {
        val exception = assertThrows(NoSuchMethodException::class.java) {
            AnnotationConditionFixtures.Defaults::class.resolve().method { name = "missing"; defaultValue(value) }
        }
        return exception.message.orEmpty()
    }

    private fun defaultValueRow(value: Any) = diagnostic(value).lines().single { it.startsWith("  defaultValue: ") }

    @Test
    fun multilineValuesStayIndentedWithoutPaddingOtherLines() {
        val longLine = "x".repeat(256)
        val message = diagnostic("$longLine\r\nsecond\n\nlast")

        val expected = "No method found matching the condition for the current class.\n" +
            "${AnnotationConditionFixtures.Defaults::class.java}\n  name: missing\n" +
            "  defaultValue: $longLine\n    second\n    \n    last\n\nSuggestion: "
        assertTrue(message, message.startsWith(expected))
    }

    @Test
    fun primitiveArraysDisplayTheirContents() {
        val values = listOf(
            booleanArrayOf(true, false) to "[true, false]",
            byteArrayOf(-1, 2) to "[-1, 2]",
            shortArrayOf(-2, 3) to "[-2, 3]",
            intArrayOf(1, 2) to "[1, 2]",
            longArrayOf(3L, 4L) to "[3, 4]",
            floatArrayOf(1.5f, -2.5f) to "[1.5, -2.5]",
            doubleArrayOf(2.5, -3.5) to "[2.5, -3.5]",
            charArrayOf('a', 'b') to "[a, b]"
        )

        values.forEach { [value, expected] -> assertEquals("  defaultValue: $expected", defaultValueRow(value)) }
    }

    @Test
    fun emptyArraysDisplayBrackets() {
        val arrays = listOf(
            emptyArray<Any>(), booleanArrayOf(), byteArrayOf(), shortArrayOf(), intArrayOf(),
            longArrayOf(), floatArrayOf(), doubleArrayOf(), charArrayOf()
        )

        arrays.forEach { value -> assertEquals("  defaultValue: []", defaultValueRow(value)) }
    }

    @Test
    fun nestedArraysDisplayElementsRecursively() {
        val values = arrayOf(
            "name", null, intArrayOf(1, 2), arrayOf("nested", null),
            listOf(byteArrayOf(3, 4), VagueType, VagueType::class, VagueType::class.java),
            String::class.java
        )

        assertEquals(
            "  defaultValue: [name, null, [1, 2], [nested, null], [[3, 4], VagueType, VagueType, VagueType], class java.lang.String]",
            defaultValueRow(values)
        )
    }

    @Test
    fun arrayLogsPreserveMatchingResults() {
        val previousOutput = System.err
        val previousLevel = KavaRef.logLevel
        val output = ByteArrayOutputStream()
        val stream = PrintStream(output)
        try {
            System.setErr(stream)
            KavaRef.logLevel = KavaRefRuntime.LogLevel.DEBUG
            val resolver = AnnotationConditionFixtures.Defaults::class.resolve()

            val numbers = resolver.method { defaultValue(intArrayOf(1)) }.map { it.self.name }
            val names = resolver.method { defaultValue(arrayOf("a", "b")) }.map { it.self.name }
            val missing = resolver.optional().method { defaultValue(intArrayOf(9, 8)) }
            val silent = resolver.optional(silent = true).method { defaultValue(intArrayOf(7, 6)) }
            val logs = output.toString()

            assertEquals(listOf("numbers"), numbers)
            assertEquals(listOf("names"), names)
            assertTrue(missing.isEmpty())
            assertTrue(silent.isEmpty())
            val summaries = logs.lines().filter { it.contains("[FILTER] Filter(") }
            assertEquals(3, summaries.size)
            assertTrue(logs, summaries[0].contains("cond={defaultValue: [1]}"))
            assertTrue(logs, summaries[0].contains("-> matched 1/3"))
            assertTrue(logs, summaries[0].contains("missed={defaultValue=2}"))
            assertTrue(logs, summaries[1].contains("cond={defaultValue: [a, b]}"))
            assertTrue(logs, summaries[2].contains("cond={defaultValue: [9, 8]}"))
            assertTrue(logs, summaries[2].contains("-> matched 0/3 [], missed={defaultValue=3}"))
            assertEquals(listOf("  defaultValue: [9, 8]"), logs.lines().filter { it.startsWith("  defaultValue: ") })
        } finally {
            KavaRef.logLevel = previousLevel
            System.setErr(previousOutput)
            stream.close()
        }
    }
}