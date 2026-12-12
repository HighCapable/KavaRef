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
package com.highcapable.kavaref.condition

import com.highcapable.kavaref.condition.base.ExecutableCondition
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.resolver.ConstructorResolver
import com.highcapable.kavaref.runtime.internal.ResolveRuntime
import com.highcapable.kavaref.runtime.internal.plan.ResolveConstructorPlan
import java.lang.reflect.AnnotatedType
import java.lang.reflect.Constructor
import java.lang.reflect.Parameter
import java.lang.reflect.Type
import java.lang.reflect.TypeVariable

/**
 * Condition for [Constructor] of [ConstructorResolver].
 */
class ConstructorCondition<T : Any> : ExecutableCondition<Constructor<T>, ConstructorResolver<T>, T>() {

    private companion object {
        const val SUPERCLASS_DEPRECATED_MESSAGE =
            "Constructors are not inherited from superclass in Java, so ConstructorCondition does not support superclass()."
        const val SUPERCLASS_EXCEPTION_MESSAGE =
            "Not allowed to call superclass() in ConstructorCondition because constructors are not inherited from superclass."
    }

    override fun name(name: String) = apply { super.name(name) }
    override fun name(condition: (String) -> Boolean) = apply { super.name(condition) }
    override fun modifiers(vararg modifiers: Modifiers) = apply { super.modifiers(*modifiers) }
    override fun modifiersNot(vararg modifiers: Modifiers) = apply { super.modifiersNot(*modifiers) }
    override fun modifiers(condition: (Set<Modifiers>) -> Boolean) = apply { super.modifiers(condition) }
    override fun isSynthetic(isSynthetic: Boolean) = apply { super.isSynthetic(isSynthetic) }
    override fun isSyntheticNot(isSynthetic: Boolean) = apply { super.isSyntheticNot(isSynthetic) }
    override fun annotations(vararg annotations: Any) = apply { super.annotations(*annotations) }
    override fun annotationsNot(vararg annotations: Any) = apply { super.annotationsNot(*annotations) }
    override fun annotations(condition: (List<Annotation>) -> Boolean) = apply { super.annotations(condition) }
    override fun annotations(type: Any, condition: (List<Annotation>) -> Boolean) = apply { super.annotations(type, condition) }
    override fun emptyAnnotations() = apply { super.emptyAnnotations() }
    override fun emptyAnnotationsNot() = apply { super.emptyAnnotationsNot() }
    override fun genericString(genericString: String) = apply { super.genericString(genericString) }
    override fun genericString(condition: (String) -> Boolean) = apply { super.genericString(condition) }

    override fun parameters(vararg types: Any) = apply { super.parameters(*types) }
    override fun parametersNot(vararg types: Any) = apply { super.parametersNot(*types) }
    override fun parameters(condition: (List<Class<*>>) -> Boolean) = apply { super.parameters(condition) }
    override fun parameters(condition: (List<Class<*>>, List<Parameter>) -> Boolean) = apply { super.parameters(condition) }
    override fun emptyParameters() = apply { super.emptyParameters() }
    override fun emptyParametersNot() = apply { super.emptyParametersNot() }
    override fun typeParameters(vararg types: TypeMatcher) = apply { super.typeParameters(*types) }
    override fun typeParametersNot(vararg types: TypeMatcher) = apply { super.typeParametersNot(*types) }
    override fun typeParameters(condition: (List<TypeVariable<*>>) -> Boolean) = apply { super.typeParameters(condition) }
    override fun emptyTypeParameters() = apply { super.emptyTypeParameters() }
    override fun emptyTypeParametersNot() = apply { super.emptyTypeParametersNot() }
    override fun parameterCount(count: Int) = apply { super.parameterCount(count) }
    override fun parameterCount(condition: (Int) -> Boolean) = apply { super.parameterCount(condition) }
    override fun exceptionTypes(vararg types: Any) = apply { super.exceptionTypes(*types) }
    override fun exceptionTypesNot(vararg types: Any) = apply { super.exceptionTypesNot(*types) }
    override fun exceptionTypes(condition: (List<Class<*>>) -> Boolean) = apply { super.exceptionTypes(condition) }
    override fun emptyExceptionTypes() = apply { super.emptyExceptionTypes() }
    override fun emptyExceptionTypesNot() = apply { super.emptyExceptionTypesNot() }
    override fun genericExceptionTypes(vararg types: TypeMatcher) = apply { super.genericExceptionTypes(*types) }
    override fun genericExceptionTypesNot(vararg types: TypeMatcher) = apply { super.genericExceptionTypesNot(*types) }
    override fun genericExceptionTypes(condition: (List<Type>) -> Boolean) = apply { super.genericExceptionTypes(condition) }
    override fun emptyGenericExceptionTypes() = apply { super.emptyGenericExceptionTypes() }
    override fun emptyGenericExceptionTypesNot() = apply { super.emptyGenericExceptionTypesNot() }
    override fun genericParameters(vararg types: TypeMatcher) = apply { super.genericParameters(*types) }
    override fun genericParametersNot(vararg types: TypeMatcher) = apply { super.genericParametersNot(*types) }
    override fun genericParameters(condition: (List<Type>) -> Boolean) = apply { super.genericParameters(condition) }
    override fun emptyGenericParameters() = apply { super.emptyGenericParameters() }
    override fun emptyGenericParametersNot() = apply { super.emptyGenericParametersNot() }
    override fun isVarArgs(isVarArgs: Boolean) = apply { super.isVarArgs(isVarArgs) }
    override fun isVarArgsNot(isVarArgs: Boolean) = apply { super.isVarArgsNot(isVarArgs) }
    override fun parameterAnnotations(vararg annotations: Set<Any>) = apply { super.parameterAnnotations(*annotations) }
    override fun parameterAnnotationsNot(vararg annotations: Set<Any>) = apply { super.parameterAnnotationsNot(*annotations) }
    override fun parameterAnnotations(condition: (List<List<Annotation>>) -> Boolean) = apply { super.parameterAnnotations(condition) }
    override fun annotatedReturnType(vararg types: Any) = apply { super.annotatedReturnType(*types) }
    override fun annotatedReturnTypeNot(vararg types: Any) = apply { super.annotatedReturnTypeNot(*types) }
    override fun annotatedReturnType(condition: (AnnotatedType) -> Boolean) = apply { super.annotatedReturnType(condition) }
    override fun annotatedReceiverType(vararg types: Any) = apply { super.annotatedReceiverType(*types) }
    override fun annotatedReceiverTypeNot(vararg types: Any) = apply { super.annotatedReceiverTypeNot(*types) }
    override fun annotatedReceiverType(condition: (AnnotatedType?) -> Boolean) = apply { super.annotatedReceiverType(condition) }
    override fun annotatedParameterTypes(vararg types: Set<Any>) = apply { super.annotatedParameterTypes(*types) }
    override fun annotatedParameterTypesNot(vararg types: Set<Any>) = apply { super.annotatedParameterTypesNot(*types) }
    override fun annotatedParameterTypes(condition: (List<AnnotatedType>) -> Boolean) = apply { super.annotatedParameterTypes(condition) }
    override fun annotatedExceptionTypes(vararg types: Set<Any>) = apply { super.annotatedExceptionTypes(*types) }
    override fun annotatedExceptionTypesNot(vararg types: Set<Any>) = apply { super.annotatedExceptionTypesNot(*types) }
    override fun annotatedExceptionTypes(condition: (List<AnnotatedType>) -> Boolean) = apply { super.annotatedExceptionTypes(condition) }

    @Suppress("DeprecatedCallableAddReplaceWith")
    @Deprecated(message = SUPERCLASS_DEPRECATED_MESSAGE, level = DeprecationLevel.ERROR)
    override fun superclass(): Nothing = error(SUPERCLASS_EXCEPTION_MESSAGE)

    @Suppress("DeprecatedCallableAddReplaceWith")
    @Deprecated(message = SUPERCLASS_DEPRECATED_MESSAGE, level = DeprecationLevel.ERROR)
    override fun superclass(interfaces: Boolean): Nothing = error(SUPERCLASS_EXCEPTION_MESSAGE)

    @Suppress("DeprecatedCallableAddReplaceWith")
    @Deprecated(message = SUPERCLASS_DEPRECATED_MESSAGE, level = DeprecationLevel.ERROR)
    override fun superclass(interfaces: Boolean, filter: (Class<*>) -> Boolean): Nothing = error(SUPERCLASS_EXCEPTION_MESSAGE)

    override fun copy() = ConstructorCondition<T>().also {
        initializeCopiedData(it)
    }

    override fun build(configuration: Configuration<T>?): List<ConstructorResolver<T>> {
        configuration?.let { checkAndSetConfiguration(it) }
        return ResolveRuntime.executor.constructors(ResolveConstructorPlan(this, this.configuration))
    }

    override val conditionStringMap get() = super.conditionStringMap
}