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
@file:Suppress("unused", "DuplicatedCode")

package com.highcapable.kavaref.condition

import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.resolver.FieldResolver
import com.highcapable.kavaref.runtime.internal.ResolveRuntime
import com.highcapable.kavaref.runtime.internal.plan.ResolveFieldPlan
import java.lang.reflect.AnnotatedType
import java.lang.reflect.Field
import java.lang.reflect.Type

/**
 * Condition for [Field] of [FieldResolver].
 */
class FieldCondition<T : Any> : MemberCondition<Field, FieldResolver<T>, T>() {

    /** @see Field.isEnumConstant */
    var isEnumConstant: Boolean? = null

    /** @see Field.isEnumConstant */
    var isEnumConstantNot: Boolean? = null

    /** @see Field.getType */
    var type: Any? = null

    /** @see Field.getType */
    var typeCondition: ((Class<*>) -> Boolean)? = null

    /** @see Field.getGenericType */
    var genericType: TypeMatcher? = null

    /** @see Field.getGenericType */
    var genericTypeCondition: ((Type) -> Boolean)? = null

    /** @see Field.getAnnotatedType */
    val annotatedType = mutableSetOf<Any>()

    /** @see Field.getAnnotatedType */
    val annotatedTypeNot = mutableSetOf<Any>()

    /** @see Field.getAnnotatedType */
    var annotatedTypeCondition: ((AnnotatedType) -> Boolean)? = null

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

    override fun superclass() = apply { super.superclass() }
    override fun superclass(interfaces: Boolean) = apply { super.superclass(interfaces) }
    override fun superclass(interfaces: Boolean, filter: (Class<*>) -> Boolean) = apply { super.superclass(interfaces, filter) }

    /** @see Field.isEnumConstant */
    fun isEnumConstant(isEnumConstant: Boolean) = apply {
        this.isEnumConstant = isEnumConstant
    }

    /** @see Field.isEnumConstant */
    fun isEnumConstantNot(isEnumConstant: Boolean) = apply {
        this.isEnumConstantNot = isEnumConstant
    }

    /** @see Field.getType */
    fun type(type: Any) = apply {
        this.type = type
    }

    /** @see Field.getType */
    fun type(condition: (Class<*>) -> Boolean) = apply {
        this.typeCondition = condition
    }

    /** @see Field.getGenericType */
    fun genericType(type: TypeMatcher) = apply {
        this.genericType = type
    }

    /** @see Field.getGenericType */
    fun genericType(condition: (Type) -> Boolean) = apply {
        this.genericTypeCondition = condition
    }

    /** @see Field.getAnnotatedType */
    fun annotatedType(vararg types: Any) = apply {
        this.annotatedType.addAll(types.toList())
    }

    /** @see Field.getAnnotatedType */
    fun annotatedTypeNot(vararg types: Any) = apply {
        this.annotatedTypeNot.addAll(types.toList())
    }

    /** @see Field.getAnnotatedType */
    fun annotatedType(condition: (AnnotatedType) -> Boolean) = apply {
        this.annotatedTypeCondition = condition
    }

    override fun initializeCopiedData(newSelf: MemberCondition<Field, FieldResolver<T>, T>) {
        super.initializeCopiedData(newSelf)

        (newSelf as? FieldCondition)?.also {
            it.isEnumConstant = isEnumConstant
            it.isEnumConstantNot = isEnumConstantNot
            it.type = type
            it.typeCondition = typeCondition
            it.genericType = genericType
            it.genericTypeCondition = genericTypeCondition
            it.annotatedType.addAll(annotatedType)
            it.annotatedTypeNot.addAll(annotatedTypeNot)
            it.annotatedTypeCondition = annotatedTypeCondition
        }
    }

    @JvmSynthetic
    override fun initializeMergedConditions(other: MemberCondition<Field, FieldResolver<T>, T>) {
        super.initializeMergedConditions(other)

        (other as? FieldCondition)?.also { condition ->
            condition.isEnumConstant?.let { isEnumConstant = it }
            condition.isEnumConstantNot?.let { isEnumConstantNot = it }
            condition.type?.let { type = it }
            condition.typeCondition?.let { typeCondition = it }
            condition.genericType?.let { genericType = it }
            condition.genericTypeCondition?.let { genericTypeCondition = it }
            condition.annotatedType.takeIf { it.isNotEmpty() }?.let {
                annotatedType.clear()
                annotatedType.addAll(it)
            }
            condition.annotatedTypeNot.takeIf { it.isNotEmpty() }?.let {
                annotatedTypeNot.clear()
                annotatedTypeNot.addAll(it)
            }
            condition.annotatedTypeCondition?.let { annotatedTypeCondition = it }
        }
    }

    override fun copy() = FieldCondition<T>().also {
        initializeCopiedData(it)
    }

    override fun build(configuration: Configuration<T>?): List<FieldResolver<T>> {
        configuration?.let { checkAndSetConfiguration(it) }
        return ResolveRuntime.executor.fields(ResolveFieldPlan(this, this.configuration))
    }

    override val conditionStringMap
        get() = super.conditionStringMap + mapOf(
            IS_ENUM_CONSTANT to isEnumConstant,
            IS_ENUM_CONSTANT_NOT to isEnumConstantNot,
            TYPE to type,
            TYPE_CONDITION to typeCondition,
            GENERIC_TYPE to genericType,
            GENERIC_TYPE_CONDITION to genericTypeCondition,
            ANNOTATED_TYPE to annotatedType,
            ANNOTATED_TYPE_NOT to annotatedTypeNot,
            ANNOTATED_TYPE_CONDITION to annotatedTypeCondition
        )

    companion object {
        const val IS_ENUM_CONSTANT = "isEnumConstant"
        const val IS_ENUM_CONSTANT_NOT = "isEnumConstantNot"
        const val TYPE = "type"
        const val TYPE_CONDITION = "typeCondition"
        const val GENERIC_TYPE = "genericType"
        const val GENERIC_TYPE_CONDITION = "genericTypeCondition"
        const val ANNOTATED_TYPE = "annotatedType"
        const val ANNOTATED_TYPE_NOT = "annotatedTypeNot"
        const val ANNOTATED_TYPE_CONDITION = "annotatedTypeCondition"
    }
}