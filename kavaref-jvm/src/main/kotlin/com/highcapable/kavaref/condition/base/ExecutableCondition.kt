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
 * This file is created by fankes on 2025/5/16.
 */
@file:Suppress("DuplicatedCode")

package com.highcapable.kavaref.condition.base

import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.resolver.base.MemberResolver
import java.lang.reflect.AnnotatedType
import java.lang.reflect.Executable
import java.lang.reflect.Member
import java.lang.reflect.Parameter
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable

/**
 * Base class for conditions that are applicable to executable members (methods and constructors) [E], [R].
 * 
 * [T] to specify the declaring class type of the executable.
 */
abstract class ExecutableCondition<E : Member, R : MemberResolver<E, T, *>, T : Any> : MemberCondition<E, R, T>() {

    /** @see Executable.getParameterTypes */
    val parameters = mutableListOf<Any>()

    /** @see Executable.getParameterTypes */
    val parametersNot = mutableListOf<Any>()

    /** @see Executable.getParameterTypes */
    var parametersCondition: ((List<Class<*>>) -> Boolean)? = null

    /** @see Executable.getParameters */
    var parametersWithTypesCondition: ((List<Class<*>>, List<Parameter>) -> Boolean)? = null

    /** @see Executable.getTypeParameters */
    val typeParameters = mutableListOf<TypeMatcher>()

    /** @see Executable.getTypeParameters */
    val typeParametersNot = mutableListOf<TypeMatcher>()

    /** @see Executable.getTypeParameters */
    var typeParametersCondition: ((List<TypeVariable<*>>) -> Boolean)? = null

    /** @see Executable.getParameterCount */
    var parameterCount: Int? = null

    /** @see Executable.getParameterCount */
    var parameterCountCondition: ((Int) -> Boolean)? = null

    /** @see Executable.getExceptionTypes */
    val exceptionTypes = mutableListOf<Any>()

    /** @see Executable.getExceptionTypes */
    val exceptionTypesNot = mutableListOf<Any>()

    /** @see Executable.getExceptionTypes */
    var exceptionTypesCondition: ((List<Class<*>>) -> Boolean)? = null

    /** @see Executable.getGenericExceptionTypes */
    val genericExceptionTypes = mutableListOf<TypeMatcher>()

    /** @see Executable.getGenericExceptionTypes */
    val genericExceptionTypesNot = mutableListOf<TypeMatcher>()

    /** @see Executable.getGenericExceptionTypes */
    var genericExceptionTypesCondition: ((List<Type>) -> Boolean)? = null

    /** @see Executable.getGenericParameterTypes */
    val genericParameters = mutableListOf<TypeMatcher>()

    /** @see Executable.getGenericParameterTypes */
    val genericParametersNot = mutableListOf<TypeMatcher>()

    /** @see Executable.getGenericParameterTypes */
    var genericParametersCondition: ((List<Type>) -> Boolean)? = null

    /** @see Executable.isVarArgs */
    var isVarArgs: Boolean? = null

    /** @see Executable.isVarArgs */
    var isVarArgsNot: Boolean? = null

    /** @see Executable.getParameterAnnotations */
    val parameterAnnotations = mutableListOf<Set<Any>>()

    /** @see Executable.getParameterAnnotations */
    val parameterAnnotationsNot = mutableListOf<Set<Any>>()

    /** @see Executable.getParameterAnnotations */
    var parameterAnnotationsCondition: ((List<List<Annotation>>) -> Boolean)? = null

    /** @see Executable.getAnnotatedReturnType */
    val annotatedReturnType = mutableSetOf<Any>()

    /** @see Executable.getAnnotatedReturnType */
    val annotatedReturnTypeNot = mutableSetOf<Any>()

    /** @see Executable.getAnnotatedReturnType */
    var annotatedReturnTypeCondition: ((AnnotatedType) -> Boolean)? = null

    /** @see Executable.getAnnotatedReceiverType */
    val annotatedReceiverType = mutableSetOf<Any>()

    /** @see Executable.getAnnotatedReceiverType */
    val annotatedReceiverTypeNot = mutableSetOf<Any>()

    /** @see Executable.getAnnotatedReceiverType */
    var annotatedReceiverTypeCondition: ((AnnotatedType?) -> Boolean)? = null

    /** @see Executable.getAnnotatedParameterTypes */
    val annotatedParameterTypes = mutableListOf<Set<Any>>()

    /** @see Executable.getAnnotatedParameterTypes */
    val annotatedParameterTypesNot = mutableListOf<Set<Any>>()

    /** @see Executable.getAnnotatedParameterTypes */
    var annotatedParameterTypesCondition: ((List<AnnotatedType>) -> Boolean)? = null

    /** @see Executable.getAnnotatedExceptionTypes */
    val annotatedExceptionTypes = mutableListOf<Set<Any>>()

    /** @see Executable.getAnnotatedExceptionTypes */
    val annotatedExceptionTypesNot = mutableListOf<Set<Any>>()

    /** @see Executable.getAnnotatedExceptionTypes */
    var annotatedExceptionTypesCondition: ((List<AnnotatedType>) -> Boolean)? = null

    /** @see Executable.getParameterTypes */
    open fun parameters(vararg types: Any) = apply {
        this.parameters.addAll(types)
    }

    /** @see Executable.getParameterTypes */
    open fun parametersNot(vararg types: Any) = apply {
        this.parametersNot.addAll(types)
    }

    /** @see Executable.getParameterTypes */
    open fun parameters(condition: (List<Class<*>>) -> Boolean) = apply {
        this.parametersCondition = condition
    }

    /** @see Executable.getParameters */
    open fun parameters(condition: (List<Class<*>>, List<Parameter>) -> Boolean) = apply {
        this.parametersWithTypesCondition = condition
    }

    /**
     * Sets [parameterCount] to `0` to match methods with no parameters.
     * @see Executable.getParameterCount
     */
    open fun emptyParameters() = apply {
        this.parameterCount = 0
    }

    /**
     * Sets [parameterCountCondition] to check if the method has parameters.
     * @see Executable.getParameterCount
     */
    open fun emptyParametersNot() = apply {
        this.parameterCountCondition = { it > 0 }
    }

    /** @see Executable.getTypeParameters */
    open fun typeParameters(vararg types: TypeMatcher) = apply {
        this.typeParameters.addAll(types)
    }

    /** @see Executable.getTypeParameters */
    open fun typeParametersNot(vararg types: TypeMatcher) = apply {
        this.typeParametersNot.addAll(types)
    }

    /** @see Executable.getTypeParameters */
    open fun typeParameters(condition: (List<TypeVariable<*>>) -> Boolean) = apply {
        this.typeParametersCondition = condition
    }

    /** @see Executable.getTypeParameters */
    open fun emptyTypeParameters() = apply {
        emptyConditions += EMPTY_TYPE_PARAMETERS
    }

    /** @see Executable.getTypeParameters */
    open fun emptyTypeParametersNot() = apply {
        emptyConditions += EMPTY_TYPE_PARAMETERS_NOT
    }

    /** @see Executable.getParameterCount */
    open fun parameterCount(count: Int) = apply {
        this.parameterCount = count
    }

    /** @see Executable.getParameterCount */
    open fun parameterCount(condition: (Int) -> Boolean) = apply {
        this.parameterCountCondition = condition
    }

    /** @see Executable.getExceptionTypes */
    open fun exceptionTypes(vararg types: Any) = apply {
        this.exceptionTypes.addAll(types)
    }

    /** @see Executable.getExceptionTypes */
    open fun exceptionTypesNot(vararg types: Any) = apply {
        this.exceptionTypesNot.addAll(types)
    }

    /** @see Executable.getExceptionTypes */
    open fun exceptionTypes(condition: (List<Class<*>>) -> Boolean) = apply {
        this.exceptionTypesCondition = condition
    }

    /** @see Executable.getExceptionTypes */
    open fun emptyExceptionTypes() = apply {
        emptyConditions += EMPTY_EXCEPTION_TYPES
    }

    /** @see Executable.getExceptionTypes */
    open fun emptyExceptionTypesNot() = apply {
        emptyConditions += EMPTY_EXCEPTION_TYPES_NOT
    }

    /** @see Executable.getGenericExceptionTypes */
    open fun genericExceptionTypes(vararg types: TypeMatcher) = apply {
        this.genericExceptionTypes.addAll(types)
    }

    /** @see Executable.getGenericExceptionTypes */
    open fun genericExceptionTypesNot(vararg types: TypeMatcher) = apply {
        this.genericExceptionTypesNot.addAll(types)
    }

    /** @see Executable.getGenericExceptionTypes */
    open fun genericExceptionTypes(condition: (List<Type>) -> Boolean) = apply {
        this.genericExceptionTypesCondition = condition
    }

    /** @see Executable.getGenericExceptionTypes */
    open fun emptyGenericExceptionTypes() = apply {
        emptyConditions += EMPTY_GENERIC_EXCEPTION_TYPES
    }

    /** @see Executable.getGenericExceptionTypes */
    open fun emptyGenericExceptionTypesNot() = apply {
        emptyConditions += EMPTY_GENERIC_EXCEPTION_TYPES_NOT
    }

    /** @see Executable.getGenericParameterTypes */
    open fun genericParameters(vararg types: TypeMatcher) = apply {
        this.genericParameters.addAll(types)
    }

    /** @see Executable.getGenericParameterTypes */
    open fun genericParametersNot(vararg types: TypeMatcher) = apply {
        this.genericParametersNot.addAll(types)
    }

    /** @see Executable.getGenericParameterTypes */
    open fun genericParameters(condition: (List<Type>) -> Boolean) = apply {
        this.genericParametersCondition = condition
    }

    /** @see Executable.getGenericParameterTypes */
    open fun emptyGenericParameters() = apply {
        emptyConditions += EMPTY_GENERIC_PARAMETERS
    }

    /** @see Executable.getGenericParameterTypes */
    open fun emptyGenericParametersNot() = apply {
        emptyConditions += EMPTY_GENERIC_PARAMETERS_NOT
    }

    /** @see Executable.isVarArgs */
    open fun isVarArgs(isVarArgs: Boolean) = apply {
        this.isVarArgs = isVarArgs
    }

    /** @see Executable.isVarArgs */
    open fun isVarArgsNot(isVarArgs: Boolean) = apply {
        this.isVarArgsNot = isVarArgs
    }

    /** @see Executable.getParameterAnnotations */
    open fun parameterAnnotations(vararg annotations: Set<Any>) = apply {
        this.parameterAnnotations.addAll(annotations)
    }

    /** @see Executable.getParameterAnnotations */
    open fun parameterAnnotationsNot(vararg annotations: Set<Any>) = apply {
        this.parameterAnnotationsNot.addAll(annotations)
    }

    /** @see Executable.getParameterAnnotations */
    open fun parameterAnnotations(condition: (List<List<Annotation>>) -> Boolean) = apply {
        this.parameterAnnotationsCondition = condition
    }

    /** @see Executable.getAnnotatedReturnType */
    open fun annotatedReturnType(vararg types: Any) = apply {
        this.annotatedReturnType.addAll(types.toList())
    }

    /** @see Executable.getAnnotatedReturnType */
    open fun annotatedReturnTypeNot(vararg types: Any) = apply {
        this.annotatedReturnTypeNot.addAll(types.toList())
    }

    /** @see Executable.getAnnotatedReturnType */
    open fun annotatedReturnType(condition: (AnnotatedType) -> Boolean) = apply {
        this.annotatedReturnTypeCondition = condition
    }

    /** @see Executable.getAnnotatedReceiverType */
    open fun annotatedReceiverType(vararg types: Any) = apply {
        this.annotatedReceiverType.addAll(types.toList())
    }

    /** @see Executable.getAnnotatedReceiverType */
    open fun annotatedReceiverTypeNot(vararg types: Any) = apply {
        this.annotatedReceiverTypeNot.addAll(types.toList())
    }

    /** @see Executable.getAnnotatedReceiverType */
    open fun annotatedReceiverType(condition: (AnnotatedType?) -> Boolean) = apply {
        this.annotatedReceiverTypeCondition = condition
    }

    /** @see Executable.getAnnotatedParameterTypes */
    open fun annotatedParameterTypes(vararg types: Set<Any>) = apply {
        this.annotatedParameterTypes.addAll(types)
    }

    /** @see Executable.getAnnotatedParameterTypes */
    open fun annotatedParameterTypesNot(vararg types: Set<Any>) = apply {
        this.annotatedParameterTypesNot.addAll(types)
    }

    /** @see Executable.getAnnotatedParameterTypes */
    open fun annotatedParameterTypes(condition: (List<AnnotatedType>) -> Boolean) = apply {
        this.annotatedParameterTypesCondition = condition
    }

    /** @see Executable.getAnnotatedExceptionTypes */
    open fun annotatedExceptionTypes(vararg types: Set<Any>) = apply {
        this.annotatedExceptionTypes.addAll(types)
    }

    /** @see Executable.getAnnotatedExceptionTypes */
    open fun annotatedExceptionTypesNot(vararg types: Set<Any>) = apply {
        this.annotatedExceptionTypesNot.addAll(types)
    }

    /** @see Executable.getAnnotatedExceptionTypes */
    open fun annotatedExceptionTypes(condition: (List<AnnotatedType>) -> Boolean) = apply {
        this.annotatedExceptionTypesCondition = condition
    }

    override fun initializeCopiedData(newSelf: MemberCondition<E, R, T>) {
        super.initializeCopiedData(newSelf)

        (newSelf as? ExecutableCondition<E, R, T>)?.also {
            it.parameters.addAll(parameters)
            it.parametersNot.addAll(parametersNot)
            it.parametersCondition = parametersCondition
            it.parametersWithTypesCondition = parametersWithTypesCondition
            it.parameterCount = parameterCount
            it.parameterCountCondition = parameterCountCondition
            it.typeParameters.addAll(typeParameters)
            it.typeParametersNot.addAll(typeParametersNot)
            it.typeParametersCondition = typeParametersCondition
            it.exceptionTypes.addAll(exceptionTypes)
            it.exceptionTypesNot.addAll(exceptionTypesNot)
            it.exceptionTypesCondition = exceptionTypesCondition
            it.genericExceptionTypes.addAll(genericExceptionTypes)
            it.genericExceptionTypesNot.addAll(genericExceptionTypesNot)
            it.genericExceptionTypesCondition = genericExceptionTypesCondition
            it.genericParameters.addAll(genericParameters)
            it.genericParametersNot.addAll(genericParametersNot)
            it.genericParametersCondition = genericParametersCondition
            it.isVarArgs = isVarArgs
            it.isVarArgsNot = isVarArgsNot
            it.parameterAnnotations.addAll(parameterAnnotations)
            it.parameterAnnotationsNot.addAll(parameterAnnotationsNot)
            it.parameterAnnotationsCondition = parameterAnnotationsCondition
            it.annotatedReturnType.addAll(annotatedReturnType)
            it.annotatedReturnTypeNot.addAll(annotatedReturnTypeNot)
            it.annotatedReturnTypeCondition = annotatedReturnTypeCondition
            it.annotatedReceiverType.addAll(annotatedReceiverType)
            it.annotatedReceiverTypeNot.addAll(annotatedReceiverTypeNot)
            it.annotatedReceiverTypeCondition = annotatedReceiverTypeCondition
            it.annotatedParameterTypes.addAll(annotatedParameterTypes)
            it.annotatedParameterTypesNot.addAll(annotatedParameterTypesNot)
            it.annotatedParameterTypesCondition = annotatedParameterTypesCondition
            it.annotatedExceptionTypes.addAll(annotatedExceptionTypes)
            it.annotatedExceptionTypesNot.addAll(annotatedExceptionTypesNot)
            it.annotatedExceptionTypesCondition = annotatedExceptionTypesCondition
        }
    }

    @JvmSynthetic
    override fun initializeMergedConditions(other: MemberCondition<E, R, T>) {
        super.initializeMergedConditions(other)

        (other as? ExecutableCondition<E, R, T>)?.also { condition ->
            condition.parameters.takeIf { it.isNotEmpty() }?.let {
                parameters.clear()
                parameters.addAll(it)
            }
            condition.parametersNot.takeIf { it.isNotEmpty() }?.let {
                parametersNot.clear()
                parametersNot.addAll(it)
            }
            condition.parametersCondition?.let { parametersCondition = it }
            condition.parametersWithTypesCondition?.let { parametersWithTypesCondition = it }
            condition.parameterCount?.let { parameterCount = it }
            condition.parameterCountCondition?.let { parameterCountCondition = it }
            condition.typeParameters.takeIf { it.isNotEmpty() }?.let {
                typeParameters.clear()
                typeParameters.addAll(it)
            }
            condition.typeParametersNot.takeIf { it.isNotEmpty() }?.let {
                typeParametersNot.clear()
                typeParametersNot.addAll(it)
            }
            condition.typeParametersCondition?.let { typeParametersCondition = it }
            condition.exceptionTypes.takeIf { it.isNotEmpty() }?.let {
                exceptionTypes.clear()
                exceptionTypes.addAll(it)
            }
            condition.exceptionTypesNot.takeIf { it.isNotEmpty() }?.let {
                exceptionTypesNot.clear()
                exceptionTypesNot.addAll(it)
            }
            condition.exceptionTypesCondition?.let { exceptionTypesCondition = it }
            condition.genericExceptionTypes.takeIf { it.isNotEmpty() }?.let {
                genericExceptionTypes.clear()
                genericExceptionTypes.addAll(it)
            }
            condition.genericExceptionTypesNot.takeIf { it.isNotEmpty() }?.let {
                genericExceptionTypesNot.clear()
                genericExceptionTypesNot.addAll(it)
            }
            condition.genericExceptionTypesCondition?.let { genericExceptionTypesCondition = it }
            condition.genericParameters.takeIf { it.isNotEmpty() }?.let {
                genericParameters.clear()
                genericParameters.addAll(it)
            }
            condition.genericParametersNot.takeIf { it.isNotEmpty() }?.let {
                genericParametersNot.clear()
                genericParametersNot.addAll(it)
            }
            condition.genericParametersCondition?.let { genericParametersCondition = it }
            condition.isVarArgs?.let { isVarArgs = it }
            condition.isVarArgsNot?.let { isVarArgsNot = it }
            condition.parameterAnnotations.takeIf { it.isNotEmpty() }?.let {
                parameterAnnotations.clear()
                parameterAnnotations.addAll(it)
            }
            condition.parameterAnnotationsNot.takeIf { it.isNotEmpty() }?.let {
                parameterAnnotationsNot.clear()
                parameterAnnotationsNot.addAll(it)
            }
            condition.parameterAnnotationsCondition?.let { parameterAnnotationsCondition = it }
            condition.annotatedReturnType.takeIf { it.isNotEmpty() }?.let {
                annotatedReturnType.clear()
                annotatedReturnType.addAll(it)
            }
            condition.annotatedReturnTypeNot.takeIf { it.isNotEmpty() }?.let {
                annotatedReturnTypeNot.clear()
                annotatedReturnTypeNot.addAll(it)
            }
            condition.annotatedReturnTypeCondition?.let { annotatedReturnTypeCondition = it }
            condition.annotatedReceiverType.takeIf { it.isNotEmpty() }?.let {
                annotatedReceiverType.clear()
                annotatedReceiverType.addAll(it)
            }
            condition.annotatedReceiverTypeNot.takeIf { it.isNotEmpty() }?.let {
                annotatedReceiverTypeNot.clear()
                annotatedReceiverTypeNot.addAll(it)
            }
            condition.annotatedReceiverTypeCondition?.let { annotatedReceiverTypeCondition = it }
            condition.annotatedParameterTypes.takeIf { it.isNotEmpty() }?.let {
                annotatedParameterTypes.clear()
                annotatedParameterTypes.addAll(it)
            }
            condition.annotatedParameterTypesNot.takeIf { it.isNotEmpty() }?.let {
                annotatedParameterTypesNot.clear()
                annotatedParameterTypesNot.addAll(it)
            }
            condition.annotatedParameterTypesCondition?.let { annotatedParameterTypesCondition = it }
            condition.annotatedExceptionTypes.takeIf { it.isNotEmpty() }?.let {
                annotatedExceptionTypes.clear()
                annotatedExceptionTypes.addAll(it)
            }
            condition.annotatedExceptionTypesNot.takeIf { it.isNotEmpty() }?.let {
                annotatedExceptionTypesNot.clear()
                annotatedExceptionTypesNot.addAll(it)
            }
            condition.annotatedExceptionTypesCondition?.let { annotatedExceptionTypesCondition = it }
        }
    }

    override val conditionStringMap
        get() = super.conditionStringMap + mapOf(
            PARAMETERS to parameters,
            PARAMETERS_NOT to parametersNot,
            PARAMETERS_CONDITION to parametersCondition,
            PARAMETERS_WITH_TYPES_CONDITION to parametersWithTypesCondition,
            PARAMETER_COUNT to parameterCount,
            PARAMETER_COUNT_CONDITION to parameterCountCondition,
            TYPE_PARAMETERS to typeParameters,
            TYPE_PARAMETERS_NOT to typeParametersNot,
            TYPE_PARAMETERS_CONDITION to typeParametersCondition,
            EXCEPTION_TYPES to exceptionTypes,
            EXCEPTION_TYPES_NOT to exceptionTypesNot,
            EXCEPTION_TYPES_CONDITION to exceptionTypesCondition,
            GENERIC_EXCEPTION_TYPES to genericExceptionTypes,
            GENERIC_EXCEPTION_TYPES_NOT to genericExceptionTypesNot,
            GENERIC_EXCEPTION_TYPES_CONDITION to genericExceptionTypesCondition,
            GENERIC_PARAMETERS to genericParameters,
            GENERIC_PARAMETERS_NOT to genericParametersNot,
            GENERIC_PARAMETERS_CONDITION to genericParametersCondition,
            IS_VAR_ARGS to isVarArgs,
            IS_VAR_ARGS_NOT to isVarArgsNot,
            PARAMETER_ANNOTATIONS to parameterAnnotations,
            PARAMETER_ANNOTATIONS_NOT to parameterAnnotationsNot,
            PARAMETER_ANNOTATIONS_CONDITION to parameterAnnotationsCondition,
            ANNOTATED_RETURN_TYPE to annotatedReturnType,
            ANNOTATED_RETURN_TYPE_NOT to annotatedReturnTypeNot,
            ANNOTATED_RETURN_TYPE_CONDITION to annotatedReturnTypeCondition,
            ANNOTATED_RECEIVER_TYPE to annotatedReceiverType,
            ANNOTATED_RECEIVER_TYPE_NOT to annotatedReceiverTypeNot,
            ANNOTATED_RECEIVER_TYPE_CONDITION to annotatedReceiverTypeCondition,
            ANNOTATED_PARAMETER_TYPES to annotatedParameterTypes,
            ANNOTATED_PARAMETER_TYPES_NOT to annotatedParameterTypesNot,
            ANNOTATED_PARAMETER_TYPES_CONDITION to annotatedParameterTypesCondition,
            ANNOTATED_EXCEPTION_TYPES to annotatedExceptionTypes,
            ANNOTATED_EXCEPTION_TYPES_NOT to annotatedExceptionTypesNot,
            ANNOTATED_EXCEPTION_TYPES_CONDITION to annotatedExceptionTypesCondition,
            EMPTY_TYPE_PARAMETERS to emptyConditionOf(EMPTY_TYPE_PARAMETERS),
            EMPTY_TYPE_PARAMETERS_NOT to emptyConditionOf(EMPTY_TYPE_PARAMETERS_NOT),
            EMPTY_EXCEPTION_TYPES to emptyConditionOf(EMPTY_EXCEPTION_TYPES),
            EMPTY_EXCEPTION_TYPES_NOT to emptyConditionOf(EMPTY_EXCEPTION_TYPES_NOT),
            EMPTY_GENERIC_EXCEPTION_TYPES to emptyConditionOf(EMPTY_GENERIC_EXCEPTION_TYPES),
            EMPTY_GENERIC_EXCEPTION_TYPES_NOT to emptyConditionOf(EMPTY_GENERIC_EXCEPTION_TYPES_NOT),
            EMPTY_GENERIC_PARAMETERS to emptyConditionOf(EMPTY_GENERIC_PARAMETERS),
            EMPTY_GENERIC_PARAMETERS_NOT to emptyConditionOf(EMPTY_GENERIC_PARAMETERS_NOT)
        )

    companion object {
        const val PARAMETERS = "parameters"
        const val PARAMETERS_NOT = "parametersNot"
        const val PARAMETERS_CONDITION = "parametersCondition"
        const val PARAMETERS_WITH_TYPES_CONDITION = "parametersWithTypesCondition"
        const val PARAMETER_COUNT = "parameterCount"
        const val PARAMETER_COUNT_CONDITION = "parameterCountCondition"
        const val TYPE_PARAMETERS = "typeParameters"
        const val TYPE_PARAMETERS_NOT = "typeParametersNot"
        const val TYPE_PARAMETERS_CONDITION = "typeParametersCondition"
        const val EXCEPTION_TYPES = "exceptionTypes"
        const val EXCEPTION_TYPES_NOT = "exceptionTypesNot"
        const val EXCEPTION_TYPES_CONDITION = "exceptionTypesCondition"
        const val GENERIC_EXCEPTION_TYPES = "genericExceptionTypes"
        const val GENERIC_EXCEPTION_TYPES_NOT = "genericExceptionTypesNot"
        const val GENERIC_EXCEPTION_TYPES_CONDITION = "genericExceptionTypesCondition"
        const val GENERIC_PARAMETERS = "genericParameters"
        const val GENERIC_PARAMETERS_NOT = "genericParametersNot"
        const val GENERIC_PARAMETERS_CONDITION = "genericParametersCondition"
        const val IS_VAR_ARGS = "isVarArgs"
        const val IS_VAR_ARGS_NOT = "isVarArgsNot"
        const val PARAMETER_ANNOTATIONS = "parameterAnnotations"
        const val PARAMETER_ANNOTATIONS_NOT = "parameterAnnotationsNot"
        const val PARAMETER_ANNOTATIONS_CONDITION = "parameterAnnotationsCondition"
        const val ANNOTATED_RETURN_TYPE = "annotatedReturnType"
        const val ANNOTATED_RETURN_TYPE_NOT = "annotatedReturnTypeNot"
        const val ANNOTATED_RETURN_TYPE_CONDITION = "annotatedReturnTypeCondition"
        const val ANNOTATED_RECEIVER_TYPE = "annotatedReceiverType"
        const val ANNOTATED_RECEIVER_TYPE_NOT = "annotatedReceiverTypeNot"
        const val ANNOTATED_RECEIVER_TYPE_CONDITION = "annotatedReceiverTypeCondition"
        const val ANNOTATED_PARAMETER_TYPES = "annotatedParameterTypes"
        const val ANNOTATED_PARAMETER_TYPES_NOT = "annotatedParameterTypesNot"
        const val ANNOTATED_PARAMETER_TYPES_CONDITION = "annotatedParameterTypesCondition"
        const val ANNOTATED_EXCEPTION_TYPES = "annotatedExceptionTypes"
        const val ANNOTATED_EXCEPTION_TYPES_NOT = "annotatedExceptionTypesNot"
        const val ANNOTATED_EXCEPTION_TYPES_CONDITION = "annotatedExceptionTypesCondition"
        const val EMPTY_TYPE_PARAMETERS = "emptyTypeParameters"
        const val EMPTY_TYPE_PARAMETERS_NOT = "emptyTypeParametersNot"
        const val EMPTY_EXCEPTION_TYPES = "emptyExceptionTypes"
        const val EMPTY_EXCEPTION_TYPES_NOT = "emptyExceptionTypesNot"
        const val EMPTY_GENERIC_EXCEPTION_TYPES = "emptyGenericExceptionTypes"
        const val EMPTY_GENERIC_EXCEPTION_TYPES_NOT = "emptyGenericExceptionTypesNot"
        const val EMPTY_GENERIC_PARAMETERS = "emptyGenericParameters"
        const val EMPTY_GENERIC_PARAMETERS_NOT = "emptyGenericParametersNot"
    }
}