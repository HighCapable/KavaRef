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

package com.highcapable.kavaref.runtime.internal.plan.base

import androidx.annotation.RestrictTo
import com.highcapable.betterandroid.system.extension.utils.AndroidVersion
import com.highcapable.kavaref.condition.base.ExecutableCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.runtime.internal.ResolveContext
import com.highcapable.kavaref.runtime.internal.matching.ResolveMatching
import java.lang.reflect.Constructor
import java.lang.reflect.Executable
import java.lang.reflect.Member
import java.lang.reflect.Method
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable

/**
 * Shared method and constructor condition interpretation.
 * @param condition the executable conditions to interpret.
 * @param configuration the shared configuration, which must not be null.
 */
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
internal abstract class ResolveExecutablePlan<T : Any, M : Member>(
    override val condition: ExecutableCondition<M, *, T>,
    configuration: MemberCondition.Configuration<T>?
) : ResolveMemberPlan<T, M>(condition, configuration) {

    override fun validate(context: ResolveContext) {
        super.validate(context)

        condition.parameters.forEach { ResolveMatching.typeClass(it, context) }
        condition.parametersNot.forEach { ResolveMatching.typeClass(it, context) }
        condition.exceptionTypes.forEach { ResolveMatching.typeClass(it, context) }
        condition.exceptionTypesNot.forEach { ResolveMatching.typeClass(it, context) }
        condition.parameterAnnotations.forEach { types ->
            types.forEach { ResolveMatching.typeClass(it, context) }
        }
        condition.parameterAnnotationsNot.forEach { types ->
            types.forEach { ResolveMatching.typeClass(it, context) }
        }
    }

    protected fun Sequence<M>.executableFilters(
        context: ResolveContext,
        condition: ExecutableCondition<*, *, *>
    ) = this
        .filter(context, ExecutableCondition.PARAMETERS, condition.parameters) { key, value ->
            ResolveMatching.compareElementTypes(context, key, value.parameterTypes.toList())
        }
        .filter(context, ExecutableCondition.PARAMETERS_NOT, condition.parametersNot) { key, value ->
            ResolveMatching.compareElementTypesNot(context, key, value.parameterTypes.toList())
        }
        .filterCondition(context, ExecutableCondition.PARAMETERS_CONDITION, condition.parametersCondition) { key, value ->
            key(value.parameterTypes.toList())
        }
        .filterCondition(context, ExecutableCondition.PARAMETERS_WITH_TYPES_CONDITION, condition.parametersWithTypesCondition) { key, value ->
            AndroidVersion.requireOrNull(AndroidVersion.O, null) {
                key(value.parameterTypes.toList(), (value as Executable).parameters.toList())
            } ?: error("getParameters requires Android API 26 or later.")
        }
        .filter(context, ExecutableCondition.PARAMETER_COUNT, condition.parameterCount) { key, value -> value.parameterCount == key }
        .filterCondition(context, ExecutableCondition.PARAMETER_COUNT_CONDITION, condition.parameterCountCondition) { key, value ->
            key(value.parameterCount)
        }
        .filter(context, ExecutableCondition.TYPE_PARAMETERS, condition.typeParameters) { key, value ->
            ResolveMatching.compareMatcherTypes(key, value.typeParameters.toList())
        }
        .filter(context, ExecutableCondition.TYPE_PARAMETERS_NOT, condition.typeParametersNot) { key, value ->
            !ResolveMatching.compareMatcherTypes(key, value.typeParameters.toList())
        }
        .filterCondition(context, ExecutableCondition.TYPE_PARAMETERS_CONDITION, condition.typeParametersCondition) { key, value ->
            key(value.typeParameters.toList())
        }
        .filterEmpty(context, condition, ExecutableCondition.EMPTY_TYPE_PARAMETERS, ExecutableCondition.EMPTY_TYPE_PARAMETERS_NOT) {
            it.typeParameters.size
        }
        .filter(context, ExecutableCondition.EXCEPTION_TYPES, condition.exceptionTypes) { key, value ->
            ResolveMatching.compareElementTypes(context, key, value.exceptionTypes.toList())
        }
        .filter(context, ExecutableCondition.EXCEPTION_TYPES_NOT, condition.exceptionTypesNot) { key, value ->
            ResolveMatching.compareElementTypesNot(context, key, value.exceptionTypes.toList())
        }
        .filterCondition(context, ExecutableCondition.EXCEPTION_TYPES_CONDITION, condition.exceptionTypesCondition) { key, value ->
            key(value.exceptionTypes.toList())
        }
        .filterEmpty(context, condition, ExecutableCondition.EMPTY_EXCEPTION_TYPES, ExecutableCondition.EMPTY_EXCEPTION_TYPES_NOT) {
            it.exceptionTypes.size
        }
        .filter(context, ExecutableCondition.GENERIC_EXCEPTION_TYPES, condition.genericExceptionTypes) { key, value ->
            ResolveMatching.compareMatcherTypes(key, value.genericExceptionTypes.toList())
        }
        .filter(context, ExecutableCondition.GENERIC_EXCEPTION_TYPES_NOT, condition.genericExceptionTypesNot) { key, value ->
            !ResolveMatching.compareMatcherTypes(key, value.genericExceptionTypes.toList())
        }
        .filterCondition(context, ExecutableCondition.GENERIC_EXCEPTION_TYPES_CONDITION, condition.genericExceptionTypesCondition) { key, value ->
            key(value.genericExceptionTypes.toList())
        }
        .filterEmpty(context, condition, ExecutableCondition.EMPTY_GENERIC_EXCEPTION_TYPES, ExecutableCondition.EMPTY_GENERIC_EXCEPTION_TYPES_NOT) {
            it.genericExceptionTypes.size
        }
        .filter(context, ExecutableCondition.GENERIC_PARAMETERS, condition.genericParameters) { key, value ->
            ResolveMatching.compareMatcherTypes(key, value.genericParameterTypes.toList())
        }
        .filter(context, ExecutableCondition.GENERIC_PARAMETERS_NOT, condition.genericParametersNot) { key, value ->
            !ResolveMatching.compareMatcherTypes(key, value.genericParameterTypes.toList())
        }
        .filterCondition(context, ExecutableCondition.GENERIC_PARAMETERS_CONDITION, condition.genericParametersCondition) { key, value ->
            key(value.genericParameterTypes.toList())
        }
        .filterEmpty(context, condition, ExecutableCondition.EMPTY_GENERIC_PARAMETERS, ExecutableCondition.EMPTY_GENERIC_PARAMETERS_NOT) {
            it.genericParameterTypes.size
        }
        .filter(context, ExecutableCondition.IS_VAR_ARGS, condition.isVarArgs) { key, value -> value.isVarArgs == key }
        .filter(context, ExecutableCondition.IS_VAR_ARGS_NOT, condition.isVarArgsNot) { key, value -> value.isVarArgs != key }
        .filter(context, ExecutableCondition.PARAMETER_ANNOTATIONS, condition.parameterAnnotations) { key, value ->
            val annotations = value.parameterAnnotations.map { it.map { e -> e.annotationClass.java } }
            ResolveMatching.compareAnnotationTypes(context, key, annotations)
        }
        .filter(context, ExecutableCondition.PARAMETER_ANNOTATIONS_NOT, condition.parameterAnnotationsNot) { key, value ->
            val annotations = value.parameterAnnotations.map { it.map { e -> e.annotationClass.java } }
            ResolveMatching.compareAnnotationTypesNot(context, key, annotations)
        }
        .filterCondition(context, ExecutableCondition.PARAMETER_ANNOTATIONS_CONDITION, condition.parameterAnnotationsCondition) { key, value ->
            key(value.parameterAnnotations.map { it.toList() })
        }

    protected val M.parameterTypes: Array<Class<*>> get() = when (this) {
        is Method -> parameterTypes
        is Constructor<*> -> parameterTypes
        else -> error("Unsupported member type: $this")
    }

    protected val M.typeParameters: Array<out TypeVariable<*>> get() = when (this) {
        is Method -> typeParameters
        is Constructor<*> -> typeParameters
        else -> error("Unsupported member type: $this")
    }

    protected val M.exceptionTypes: Array<Class<*>> get() = when (this) {
        is Method -> exceptionTypes
        is Constructor<*> -> exceptionTypes
        else -> error("Unsupported member type: $this")
    }

    protected val M.genericExceptionTypes: Array<Type> get() = when (this) {
        is Method -> genericExceptionTypes
        is Constructor<*> -> genericExceptionTypes
        else -> error("Unsupported member type: $this")
    }

    protected val M.genericParameterTypes: Array<Type> get() = when (this) {
        is Method -> genericParameterTypes
        is Constructor<*> -> genericParameterTypes
        else -> error("Unsupported member type: $this")
    }

    protected val M.isVarArgs: Boolean get() = when (this) {
        is Method -> isVarArgs
        is Constructor<*> -> isVarArgs
        else -> error("Unsupported member type: $this")
    }

    protected val M.parameterAnnotations: Array<Array<Annotation>> get() = when (this) {
        is Method -> parameterAnnotations
        is Constructor<*> -> parameterAnnotations
        else -> error("Unsupported member type: $this")
    }

    protected val M.parameterCount get() = AndroidVersion.requireOrNull(AndroidVersion.O, null) {
        (this as Executable).parameterCount
    } ?: parameterTypes.size
}