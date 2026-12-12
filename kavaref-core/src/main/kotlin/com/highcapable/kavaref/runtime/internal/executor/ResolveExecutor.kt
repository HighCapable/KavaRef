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
package com.highcapable.kavaref.runtime.internal.executor

import androidx.annotation.RestrictTo
import com.highcapable.kavaref.resolver.ConstructorResolver
import com.highcapable.kavaref.resolver.FieldResolver
import com.highcapable.kavaref.resolver.MethodResolver
import com.highcapable.kavaref.runtime.annotation.InternalApi
import com.highcapable.kavaref.runtime.internal.plan.base.ResolvePlan
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * Executes platform filters and creates common resolver results.
 */
@InternalApi
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
interface ResolveExecutor {

    /**
     * Resolves methods and binds the configured instance to each result.
     * @param plan the platform conditions and configuration to resolve members with.
     * @return [List]<[MethodResolver]<[T]>>
     */
    fun <T : Any> methods(plan: ResolvePlan<T, Method>): List<MethodResolver<T>>

    /**
     * Resolves constructors of the starting class.
     * @param plan the platform conditions and configuration to resolve members with.
     * @return [List]<[ConstructorResolver]<[T]>>
     */
    fun <T : Any> constructors(plan: ResolvePlan<T, Constructor<T>>): List<ConstructorResolver<T>>

    /**
     * Resolves fields and binds the configured instance to each result.
     * @param plan the platform conditions and configuration to resolve members with.
     * @return [List]<[FieldResolver]<[T]>>
     */
    fun <T : Any> fields(plan: ResolvePlan<T, Field>): List<FieldResolver<T>>
}