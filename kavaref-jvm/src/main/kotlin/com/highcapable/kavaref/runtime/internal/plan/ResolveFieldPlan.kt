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
package com.highcapable.kavaref.runtime.internal.plan

import com.highcapable.kavaref.condition.FieldCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.runtime.internal.ResolveContext
import com.highcapable.kavaref.runtime.internal.matching.ResolveMatching
import com.highcapable.kavaref.runtime.internal.plan.base.ResolveMemberPlan
import java.lang.reflect.Field

/**
 * Interprets field conditions without executing the resolve pipeline.
 * @param condition the field conditions to interpret.
 * @param configuration the shared configuration, which must not be null.
 */
internal class ResolveFieldPlan<T : Any>(
    override val condition: FieldCondition<T>,
    configuration: MemberCondition.Configuration<T>?
) : ResolveMemberPlan<T, Field>(condition, configuration) {

    override fun validate(context: ResolveContext) {
        super.validate(context)

        condition.type?.let {
            ResolveMatching.typeClass(it, context, noVague = "Field: type")
        }
        condition.annotatedType.forEach { ResolveMatching.typeClass(it, context) }
        condition.annotatedTypeNot.forEach { ResolveMatching.typeClass(it, context) }
    }

    override fun filter(candidates: List<Field>, context: ResolveContext) = candidates
        .asSequence()
        .baseFilters(context, condition)
        .filter(context, FieldCondition.IS_ENUM_CONSTANT, condition.isEnumConstant) { key, value -> value.isEnumConstant == key }
        .filter(context, FieldCondition.IS_ENUM_CONSTANT_NOT, condition.isEnumConstantNot) { key, value -> value.isEnumConstant != key }
        .filter(context, FieldCondition.TYPE, condition.type) { key, value ->
            value.type == ResolveMatching.typeClass(key, context, noVague = "Field: type")
        }
        .filterCondition(context, FieldCondition.TYPE_CONDITION, condition.typeCondition) { key, value -> key(value.type) }
        .filter(context, FieldCondition.GENERIC_TYPE, condition.genericType) { key, value -> key.matches(value.genericType) }
        .filterCondition(context, FieldCondition.GENERIC_TYPE_CONDITION, condition.genericTypeCondition) { key, value ->
            key(value.genericType)
        }
        .filter(context, FieldCondition.ANNOTATED_TYPE, condition.annotatedType) { key, value ->
            val annotations = value.annotatedType.annotations.map { it.annotationClass.java }
            ResolveMatching.compareAnnotationTypes(context, key, annotations)
        }
        .filter(context, FieldCondition.ANNOTATED_TYPE_NOT, condition.annotatedTypeNot) { key, value ->
            val annotations = value.annotatedType.annotations.map { it.annotationClass.java }
            ResolveMatching.compareAnnotationTypesNot(context, key, annotations)
        }
        .filterCondition(context, FieldCondition.ANNOTATED_TYPE_CONDITION, condition.annotatedTypeCondition) { key, value ->
            key(value.annotatedType)
        }
        .toList()
}