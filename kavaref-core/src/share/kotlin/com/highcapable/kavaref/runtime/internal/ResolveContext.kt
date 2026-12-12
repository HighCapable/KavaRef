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
 * This file is created by fankes on 2026/12/7.
 */
package com.highcapable.kavaref.runtime.internal

import androidx.annotation.RestrictTo
import com.highcapable.kavaref.runtime.annotation.InternalApi

/**
 * Type resolution and condition evaluation for a single execution.
 */
@InternalApi
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
interface ResolveContext {

    /** Whether missing type names use optional matching rules. */
    val isOptional: Boolean

    /**
     * Resolves a name once per execution, retaining failures.
     * @param name the binary class name to resolve.
     * @return [Result]<[Class]>
     */
    fun resolveType(name: String): Result<Class<*>>

    /**
     * Evaluates an enabled condition without suppressing errors, null and empty collection keys are skipped.
     * @param name the condition name used in diagnostics.
     * @param key the condition value, or null to skip evaluation.
     * @param candidate the candidate used in diagnostic output.
     * @param predicate the comparison to perform with the enabled condition value.
     * @return [Boolean]
     */
    fun <K : Any> testFixed(name: String, key: K?, candidate: Any, predicate: (K) -> Boolean): Boolean

    /**
     * Records user predicate errors as a candidate mismatch.
     * @param name the condition name used in diagnostics.
     * @param candidate the candidate associated with a predicate failure.
     * @param predicate the runtime condition to evaluate.
     * @return [Boolean]
     */
    fun testRuntime(name: String, candidate: Any, predicate: () -> Boolean): Boolean
}