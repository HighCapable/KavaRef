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
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.runtime.internal.ResolveConfiguration
import com.highcapable.kavaref.runtime.internal.ResolveContext
import com.highcapable.kavaref.runtime.internal.matching.ResolveMatching
import java.lang.reflect.AnnotatedElement
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Member
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * Shared configuration and member condition interpretation for resolve plans.
 * @param condition the member conditions to interpret.
 * @param configuration the shared configuration, which must not be null.
 */
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
internal abstract class ResolveMemberPlan<T : Any, M : Member>(
    protected open val condition: MemberCondition<M, *, T>,
    configuration: MemberCondition.Configuration<T>?
) : ResolvePlan<T, M> {

    final override val configuration: ResolveConfiguration<T>

    init {
        require(configuration != null) {
            "You must provide a configuration to resolve the member, use build(configuration)."
        }

        this.configuration = object : ResolveConfiguration<T> {
            override val declaringClass get() = configuration.declaringClass
            override val memberInstance get() = configuration.memberInstance
            override val processorResolver get() = configuration.processorResolver
            override val superclass get() = configuration.superclass.toResolveMode()
            override val optional get() = when (configuration.optional) {
                MemberCondition.Configuration.Optional.NO -> ResolveConfiguration.Optional.NO
                MemberCondition.Configuration.Optional.NOTICE -> ResolveConfiguration.Optional.NOTICE
                MemberCondition.Configuration.Optional.SILENT -> ResolveConfiguration.Optional.SILENT
            }
        }
    }

    final override val superclass get() = maxOf(condition.superclassMode.toResolveMode(), configuration.superclass)
    final override val superclassFilter get() = condition.superclassFilter

    override fun validate(context: ResolveContext) {
        condition.annotations.forEach { ResolveMatching.typeClass(it, context) }
        condition.annotationsNot.forEach { ResolveMatching.typeClass(it, context) }
        condition.annotationsByTypeCondition?.first?.let { ResolveMatching.annotationClass(it, context) }
    }

    final override fun describe() = condition.conditionStringMap

    private fun MemberCondition.Configuration.Superclass.toResolveMode() = when (this) {
        MemberCondition.Configuration.Superclass.NO -> ResolveConfiguration.Superclass.NO
        MemberCondition.Configuration.Superclass.NORMAL -> ResolveConfiguration.Superclass.NORMAL
        MemberCondition.Configuration.Superclass.INCLUDE_INTERFACES -> ResolveConfiguration.Superclass.INCLUDE_INTERFACES
    }

    protected fun <M> Sequence<M>.baseFilters(
        context: ResolveContext,
        condition: MemberCondition<*, *, *>
    ) where M : Member, M : AnnotatedElement = this
        .filter(context, MemberCondition.NAME, condition.name) { key, value -> value.name == key }
        .filterCondition(context, MemberCondition.NAME_CONDITION, condition.nameCondition) { key, value -> key(value.name) }
        .filter(context, MemberCondition.MODIFIERS, condition.modifiers) { key, value ->
            key.all { it.matches(value.sourceModifiers) }
        }
        .filter(context, MemberCondition.MODIFIERS_NOT, condition.modifiersNot) { key, value ->
            key.none { it.matches(value.sourceModifiers) }
        }
        .filterCondition(context, MemberCondition.MODIFIERS_CONDITION, condition.modifiersCondition) { key, value ->
            key(Modifiers.matching(value.sourceModifiers))
        }
        .filter(context, MemberCondition.IS_SYNTHETIC, condition.isSynthetic) { key, value -> value.isSynthetic == key }
        .filter(context, MemberCondition.IS_SYNTHETIC_NOT, condition.isSyntheticNot) { key, value -> value.isSynthetic != key }
        .filter(context, MemberCondition.ANNOTATIONS, condition.annotations) { key, value ->
            val annotations = value.declaredAnnotations.map { it.annotationClass.java }
            ResolveMatching.compareAnnotationTypes(context, key, annotations)
        }
        .filter(context, MemberCondition.ANNOTATIONS_NOT, condition.annotationsNot) { key, value ->
            val annotations = value.declaredAnnotations.map { it.annotationClass.java }
            ResolveMatching.compareAnnotationTypesNot(context, key, annotations)
        }
        .filterCondition(context, MemberCondition.ANNOTATIONS_CONDITION, condition.annotationsCondition) { key, value ->
            key(value.declaredAnnotations.toList())
        }
        .filterCondition(context, MemberCondition.ANNOTATIONS_BY_TYPE_CONDITION, condition.annotationsByTypeCondition) { key, value ->
            val type = ResolveMatching.annotationClass(key.first, context)
            type != null && key.second(AndroidVersion.requireOrNull(AndroidVersion.N, null) {
                value.getDeclaredAnnotationsByType(type).toList()
            } ?: error("getDeclaredAnnotationsByType requires Android API 24 or later."))
        }
        .filterEmpty(context, condition, MemberCondition.EMPTY_ANNOTATIONS, MemberCondition.EMPTY_ANNOTATIONS_NOT) { it.declaredAnnotations.size }
        .filter(context, MemberCondition.GENERIC_STRING, condition.genericString) { key, value -> value.genericString == key }
        .filterCondition(context, MemberCondition.GENERIC_STRING_CONDITION, condition.genericStringCondition) { key, value -> key(value.genericString) }

    protected fun <T : Any, R : Any> Sequence<T>.filter(
        context: ResolveContext,
        name: String,
        key: R?,
        predicate: (key: R, value: T) -> Boolean
    ) = if (key != null && !(key is Collection<*> && key.isEmpty()))
        filter { value -> context.testFixed(name, key, value) { predicate(it, value) } }
    else this

    protected fun <T : Any, R : Any> Sequence<T>.filterCondition(
        context: ResolveContext,
        name: String,
        key: R?,
        predicate: (key: R, value: T) -> Boolean
    ) = filter(context, name, key) { conditionKey, value ->
        context.testRuntime(name, value) { predicate(conditionKey, value) }
    }

    protected fun <T : Any> Sequence<T>.filterEmpty(
        context: ResolveContext,
        condition: MemberCondition<*, *, *>,
        name: String,
        notName: String,
        size: (T) -> Int
    ) = filter(context, name, name.takeIf { it in condition.emptyConditions }) { _, value -> size(value) == 0 }
        .filter(context, notName, notName.takeIf { it in condition.emptyConditions }) { _, value -> size(value) > 0 }

    /**
     * Gets the source-level modifiers of the member.
     *
     * The JVM reuses some modifier bits for bridge and varargs methods,
     * so they are masked out by the member type to avoid false matches.
     */
    private val Member.sourceModifiers get() = modifiers and when (this) {
        is Method -> Modifier.methodModifiers()
        is Constructor<*> -> Modifier.constructorModifiers()
        is Field -> Modifier.fieldModifiers()
        else -> modifiers
    }

    private val Member.genericString get() = when (this) {
        is Method -> toGenericString()
        is Constructor<*> -> toGenericString()
        is Field -> toGenericString()
        else -> error("Unsupported member type: $this")
    }
}