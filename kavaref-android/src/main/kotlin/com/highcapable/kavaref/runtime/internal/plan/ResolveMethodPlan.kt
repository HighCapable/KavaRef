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
 * This file is created by fankes on 2026/12/8.
 */
@file:Suppress("NewApi")

package com.highcapable.kavaref.runtime.internal.plan

import androidx.annotation.RestrictTo
import com.highcapable.betterandroid.system.extension.utils.AndroidVersion
import com.highcapable.kavaref.condition.MethodCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.runtime.internal.ResolveContext
import com.highcapable.kavaref.runtime.internal.matching.ResolveMatching
import com.highcapable.kavaref.runtime.internal.plan.base.ResolveExecutablePlan
import java.lang.reflect.Method

/**
 * Interprets method conditions without executing the resolve pipeline.
 * @param condition the method conditions to interpret.
 * @param configuration the shared configuration, which must not be null.
 */
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
internal class ResolveMethodPlan<T : Any>(
    override val condition: MethodCondition<T>,
    configuration: MemberCondition.Configuration<T>?
) : ResolveExecutablePlan<T, Method>(condition, configuration) {

    override fun validate(context: ResolveContext) {
        super.validate(context)

        condition.returnType?.let {
            ResolveMatching.typeClass(it, context, noVague = "Method: returnType")
        }
    }

    override fun filter(candidates: List<Method>, context: ResolveContext) = candidates
        .asSequence()
        .baseFilters(context, condition)
        .executableFilters(context, condition)
        .filter(context, MethodCondition.RETURN_TYPE, condition.returnType) { key, value ->
            value.returnType == ResolveMatching.typeClass(key, context, noVague = "Method: returnType")
        }
        .filterCondition(context, MethodCondition.RETURN_TYPE_CONDITION, condition.returnTypeCondition) { key, value ->
            key(value.returnType)
        }
        .filter(context, MethodCondition.GENERIC_RETURN_TYPE, condition.genericReturnType) { key, value ->
            key.matches(value.genericReturnType)
        }
        .filterCondition(context, MethodCondition.GENERIC_RETURN_TYPE_CONDITION, condition.genericReturnTypeCondition) { key, value ->
            key(value.genericReturnType)
        }
        .filter(context, MethodCondition.IS_BRIDGE, condition.isBridge) { key, value -> value.isBridge == key }
        .filter(context, MethodCondition.IS_BRIDGE_NOT, condition.isBridgeNot) { key, value -> value.isBridge != key }
        .filterCondition(context, MethodCondition.IS_DEFAULT, condition.isDefault) { key, value -> value.requireDefault == key }
        .filterCondition(context, MethodCondition.IS_DEFAULT_NOT, condition.isDefaultNot) { key, value -> value.requireDefault != key }
        .filter(context, MethodCondition.DEFAULT_VALUE, condition.defaultValue) { key, value ->
            // The default value of an annotation method can be an array, compare its content instead of its reference.
            arrayOf(value.defaultValue).contentDeepEquals(arrayOf(key))
        }
        .filterCondition(context, MethodCondition.DEFAULT_VALUE_CONDITION, condition.defaultValueCondition) { key, value ->
            key(value.defaultValue)
        }
        .toList()

    private val Method.requireDefault get() = AndroidVersion.requireOrNull(AndroidVersion.N, null) {
        isDefault
    } ?: error("isDefault requires Android API 24 or later.")
}