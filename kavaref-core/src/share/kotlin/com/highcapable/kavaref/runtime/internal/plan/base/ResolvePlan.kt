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
package com.highcapable.kavaref.runtime.internal.plan.base

import androidx.annotation.RestrictTo
import com.highcapable.kavaref.runtime.annotation.InternalApi
import com.highcapable.kavaref.runtime.internal.ResolveConfiguration
import com.highcapable.kavaref.runtime.internal.ResolveContext
import java.lang.reflect.Member

/**
 * Platform interpretation of one member filter.
 */
@InternalApi
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
interface ResolvePlan<T : Any, M : Member> {

    /** Configuration shared with the calling scope. */
    val configuration: ResolveConfiguration<T>

    /** Effective hierarchy search mode. */
    val superclass: ResolveConfiguration.Superclass

    /** Optional class predicate, including the starting class. */
    val superclassFilter: ((Class<*>) -> Boolean)?

    /**
     * Validates fixed inputs before enumerating members.
     * @param context the context used to resolve fixed type inputs.
     */
    fun validate(context: ResolveContext)

    /**
     * Applies platform conditions in their evaluation order.
     * @param candidates the members enumerated for the current search class.
     * @param context the context used to resolve types and evaluate conditions.
     * @return [List]<[M]>
     */
    fun filter(candidates: List<M>, context: ResolveContext): List<M>

    /**
     * Conditions in diagnostic display order.
     * @return [Map]<[String], [Any] or null>
     */
    fun describe(): Map<String, Any?>
}