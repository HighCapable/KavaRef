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

class ArrayDiagnosticTest {

    private fun diagnostic(value: Any): String {
        val exception = assertThrows(NoSuchMethodException::class.java) {
            AnnotationConditionFixtures.Defaults::class.resolve().method { name = "missing"; defaultValue(value) }
        }
        return exception.message.orEmpty().lines().single { it.startsWith("| defaultValue ") }.split('|')[2].trim()
    }

    /** Failed lookups display each primitive array's values in the condition table. */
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

        values.forEach { (value, expected) -> assertEquals(expected, diagnostic(value)) }
    }

    /** Empty object and primitive arrays remain visible as empty array values. */
    @Test
    fun emptyArraysDisplayBrackets() {
        val arrays = listOf(
            emptyArray<Any>(), booleanArrayOf(), byteArrayOf(), shortArrayOf(), intArrayOf(),
            longArrayOf(), floatArrayOf(), doubleArrayOf(), charArrayOf()
        )

        arrays.forEach { value -> assertEquals("[]", diagnostic(value)) }
    }

    /** Nested arrays and collections retain nulls, class names and vague type placeholders. */
    @Test
    fun nestedArraysDisplayElementsRecursively() {
        val values = arrayOf(
            "name", null, intArrayOf(1, 2), arrayOf("nested", null),
            listOf(byteArrayOf(3, 4), VagueType, VagueType::class, VagueType::class.java),
            String::class.java
        )

        assertEquals(
            "[name, null, [1, 2], [nested, null], [[3, 4], VagueType, VagueType, VagueType], class java.lang.String]",
            diagnostic(values)
        )
    }

    /** Debug and optional warning logs display array values while matching still compares their contents. */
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
            assertTrue(logs, logs.contains("[HIT] defaultValue: [1] [RESOLVED]"))
            assertTrue(logs, logs.contains("[HIT] defaultValue: [a, b] [RESOLVED]"))
            assertTrue(logs, logs.contains("[MISS] defaultValue: [9, 8] [RESOLVED]"))
            val row = logs.lines().single { it.startsWith("| defaultValue ") }.split('|')[2].trim()
            assertEquals("[9, 8]", row)
        } finally {
            KavaRef.logLevel = previousLevel
            System.setErr(previousOutput)
            stream.close()
        }
    }
}