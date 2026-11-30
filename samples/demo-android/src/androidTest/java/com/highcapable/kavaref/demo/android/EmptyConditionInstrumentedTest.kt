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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmptyConditionInstrumentedTest {

    private val throwing = listOf("throwing", "throwingGeneric")

    private fun names(condition: MethodCondition<EmptyConditionFixtures>.() -> Unit) =
        EmptyConditionFixtures::class.resolve().optional(silent = true).method(condition).map { it.self.name }.sorted()

    /** Empty annotation conditions and their negation distinguish annotated and unannotated methods. */
    @Test
    fun emptyAnnotationsMatchMembersWithoutAnnotations() {
        assertTrue("plain" in names { emptyAnnotations() })
        assertTrue("annotated" !in names { emptyAnnotations() })
        assertEquals(listOf("annotated"), names { emptyAnnotationsNot() })
    }

    /** Empty type parameter conditions and their negation distinguish generic and nongeneric methods. */
    @Test
    fun emptyTypeParametersMatchNonGenericExecutables() {
        assertEquals(listOf("generic", "throwingGeneric"), names { emptyTypeParametersNot() })
        assertTrue(names { emptyTypeParameters() }.none { it == "generic" || it == "throwingGeneric" })
    }

    /** Empty raw and generic exception conditions and their negation distinguish methods declaring exceptions. */
    @Test
    fun emptyExceptionTypesMatchExecutablesWithoutExceptions() {
        assertEquals(throwing, names { emptyExceptionTypesNot() })
        assertEquals(throwing, names { emptyGenericExceptionTypesNot() })
        assertTrue(names { emptyExceptionTypes() }.none { it in throwing })
        assertTrue(names { emptyGenericExceptionTypes() }.none { it in throwing })
    }
}