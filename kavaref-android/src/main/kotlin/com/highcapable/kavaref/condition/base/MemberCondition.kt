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
@file:Suppress("NewApi")

package com.highcapable.kavaref.condition.base

import androidx.annotation.RequiresApi
import com.highcapable.betterandroid.system.extension.utils.AndroidVersion
import com.highcapable.kavaref.android.generated.AndroidProperties
import com.highcapable.kavaref.condition.type.Modifiers
import com.highcapable.kavaref.resolver.base.MemberResolver
import com.highcapable.kavaref.resolver.processor.MemberProcessor
import java.lang.reflect.AnnotatedElement
import java.lang.reflect.Executable
import java.lang.reflect.Field
import java.lang.reflect.Member
import kotlin.reflect.KClass

/**
 * Base class for defining conditions on members [M], [R].
 * 
 * [T] to specify the declaring class type of the member.
 */
abstract class MemberCondition<M : Member, R : MemberResolver<M, T, *>, T : Any> {

    /**
     * Configures initial conditions.
     * @param declaringClass the class that declares the member.
     * @param memberInstance the instance of the resolved member, default is null.
     * @param processorResolver the resolver for processing members, if set,
     * it will be used to resolve members instead of the default resolver.
     * If you want to change the global processor resolver, you can set it using [MemberProcessor.globalResolver].
     * @param superclass the superclass mode, which means that when the condition cannot find the corresponding member,
     * it will search the [declaringClass]'s superclasses (and interfaces), default is [Superclass.NO].
     * It applies to every condition built with this configuration, use [MemberCondition.superclass] to enable it for a single condition.
     * @param optional the optional mode, which means that when the condition cannot find the corresponding member,
     * do not throw an exception but return an empty list, whether to print logs depends on [Optional], default is [Optional.NO].
     */
    data class Configuration<T : Any>(
        val declaringClass: Class<T>,
        val memberInstance: T? = null,
        var processorResolver: MemberProcessor.Resolver? = null,
        var superclass: Superclass = Superclass.NO,
        var optional: Optional = Optional.NO
    ) {

        /**
         * Optional mode for handling member resolution.
         */
        enum class Optional {
            /** Does not use optional mode. */
            NO,

            /**
             * Enables optional mode to minimize exception prompts (does not throw
             * exceptions), but the warning log will still be printed.
             */
            NOTICE,

            /**
             * Enables optional mode to minimize exception prompts (does not throw
             * exceptions) and does not print any logs.
             */
            SILENT
        }

        /**
         * Superclass mode for searching members in the inheritance hierarchy.
         */
        enum class Superclass {
            /** Does not use superclass mode. */
            NO,

            /** Searches the superclasses until `java.lang.Object` (including `java.lang.Object` itself). */
            NORMAL,

            /**
             * Searches the superclasses like [NORMAL], then searches all the interfaces,
             * a sub-interface is always searched before its super-interfaces.
             */
            INCLUDE_INTERFACES
        }

        companion object {

            /**
             * Creates a new instance of [Configuration].
             * @return [Configuration]
             */
            @JvmStatic
            @JvmOverloads
            fun <T : Any> Class<T>.createConfiguration(
                memberInstance: T? = null,
                processorResolver: MemberProcessor.Resolver? = null,
                superclass: Superclass = Superclass.NO,
                optional: Optional = Optional.NO
            ) = Configuration(declaringClass = this, memberInstance, processorResolver, superclass, optional)
        }
    }

    /**
     * The configuration of this condition.
     *
     * A scope assigns it when creating the condition. Manually created conditions receive it through [build].
     */
    @get:JvmSynthetic
    @set:JvmSynthetic
    @get:JvmName($$"getConfiguration$$${AndroidProperties.PROJECT_KAVAREF_CORE_COMPILER_MODULE_NAME}")
    @set:JvmName($$"setConfiguration$$${AndroidProperties.PROJECT_KAVAREF_CORE_COMPILER_MODULE_NAME}")
    internal var configuration: Configuration<T>? = null

    /** The superclass mode set by [superclass] for this condition only. */
    @get:JvmSynthetic
    @set:JvmSynthetic
    internal var superclassMode = Configuration.Superclass.NO

    /** The class filter set by [superclass] for this condition only. */
    @get:JvmSynthetic
    @set:JvmSynthetic
    internal var superclassFilter: ((Class<*>) -> Boolean)? = null

    /** The names of the empty conditions that have been set. */
    @get:JvmSynthetic
    internal val emptyConditions = mutableSetOf<String>()

    /** @see Member.getName */
    var name: String? = null

    /** @see Member.getName */
    var nameCondition: ((String) -> Boolean)? = null

    /** @see Member.getModifiers */
    val modifiers = mutableSetOf<Modifiers>()

    /** @see Member.getModifiers */
    val modifiersNot = mutableSetOf<Modifiers>()

    /** @see Member.getModifiers */
    var modifiersCondition: ((Set<Modifiers>) -> Boolean)? = null

    /** @see Member.isSynthetic */
    var isSynthetic: Boolean? = null

    /** @see Member.isSynthetic */
    var isSyntheticNot: Boolean? = null

    /** @see AnnotatedElement.getDeclaredAnnotations */
    val annotations = mutableSetOf<Any>()

    /** @see AnnotatedElement.getDeclaredAnnotations */
    val annotationsNot = mutableSetOf<Any>()

    /** @see AnnotatedElement.getDeclaredAnnotations */
    var annotationsCondition: ((List<Annotation>) -> Boolean)? = null

    /**
     * The annotation type and condition for its declared instances.
     * @see AnnotatedElement.getDeclaredAnnotationsByType
     */
    @RequiresApi(AndroidVersion.N)
    @get:RequiresApi(AndroidVersion.N)
    @set:RequiresApi(AndroidVersion.N)
    var annotationsByTypeCondition: Pair<Any, (List<Annotation>) -> Boolean>? = null

    /**
     * @see Executable.toGenericString
     * @see Field.toGenericString
     */
    var genericString: String? = null

    /**
     * @see Executable.toGenericString
     * @see Field.toGenericString
     */
    var genericStringCondition: ((String) -> Boolean)? = null

    /** @see Member.getName */
    open fun name(name: String) = apply {
        this.name = name
    }

    /** @see Member.getName */
    open fun name(condition: (String) -> Boolean) = apply {
        this.nameCondition = condition
    }

    /** @see Member.getModifiers */
    open fun modifiers(vararg modifiers: Modifiers) = apply {
        this.modifiers.addAll(modifiers)
    }

    /** @see Member.getModifiers */
    open fun modifiersNot(vararg modifiers: Modifiers) = apply {
        this.modifiersNot.addAll(modifiers)
    }

    /** @see Member.getModifiers */
    open fun modifiers(condition: (Set<Modifiers>) -> Boolean) = apply {
        this.modifiersCondition = condition
    }

    /** @see Member.isSynthetic */
    open fun isSynthetic(isSynthetic: Boolean) = apply {
        this.isSynthetic = isSynthetic
    }

    /** @see Member.isSynthetic */
    open fun isSyntheticNot(isSynthetic: Boolean) = apply {
        this.isSyntheticNot = isSynthetic
    }

    /** @see AnnotatedElement.getDeclaredAnnotations */
    open fun annotations(vararg annotations: Any) = apply {
        this.annotations.addAll(annotations.toList())
    }

    /** @see AnnotatedElement.getDeclaredAnnotations */
    open fun annotationsNot(vararg annotations: Any) = apply {
        this.annotationsNot.addAll(annotations.toList())
    }

    /** @see AnnotatedElement.getDeclaredAnnotations */
    open fun annotations(condition: (List<Annotation>) -> Boolean) = apply {
        this.annotationsCondition = condition
    }

    /**
     * Matches the declared annotations of [type], expanding repeatable annotation containers.
     *
     * The condition receives an empty list when no annotations of the specified type are present.
     * Other annotation conditions still use the original declared annotations.
     * @see AnnotatedElement.getDeclaredAnnotationsByType
     * @param type the annotation type, specified as a [Class], [KClass], class name or annotation instance.
     * @param condition the condition for the annotation instances, in their original order.
     */
    @RequiresApi(AndroidVersion.N)
    open fun annotations(type: Any, condition: (List<Annotation>) -> Boolean) = apply {
        this.annotationsByTypeCondition = type to condition
    }

    /** @see AnnotatedElement.getDeclaredAnnotations */
    open fun emptyAnnotations() = apply {
        emptyConditions += EMPTY_ANNOTATIONS
    }

    /** @see AnnotatedElement.getDeclaredAnnotations */
    open fun emptyAnnotationsNot() = apply {
        emptyConditions += EMPTY_ANNOTATIONS_NOT
    }

    /**
     * @see Executable.toGenericString
     * @see Field.toGenericString
     */
    open fun genericString(genericString: String) = apply {
        this.genericString = genericString
    }

    /**
     * @see Executable.toGenericString
     * @see Field.toGenericString
     */
    open fun genericString(condition: (String) -> Boolean) = apply {
        this.genericStringCondition = condition
    }

    /**
     * Enables superclass mode for this condition only.
     *
     * It does not affect other conditions created from the same scope.
     * @see Configuration.Superclass.NORMAL
     */
    open fun superclass() = apply {
        superclassMode = maxOf(superclassMode, Configuration.Superclass.NORMAL)
    }

    /**
     * Enables superclass mode for this condition only.
     *
     * It does not affect other conditions created from the same scope.
     * @param interfaces whether to search all the interfaces after the superclasses.
     * @see Configuration.Superclass.NORMAL
     * @see Configuration.Superclass.INCLUDE_INTERFACES
     */
    open fun superclass(interfaces: Boolean) = apply {
        val mode = if (interfaces) Configuration.Superclass.INCLUDE_INTERFACES else Configuration.Superclass.NORMAL
        superclassMode = maxOf(superclassMode, mode)
    }

    /**
     * Enables superclass mode for this condition only.
     *
     * It does not affect other conditions created from the same scope.
     * @param interfaces whether to search all the interfaces after the superclasses.
     * @param filter whether to search the members of each class, including the current class.
     * @see Configuration.Superclass.NORMAL
     * @see Configuration.Superclass.INCLUDE_INTERFACES
     */
    open fun superclass(interfaces: Boolean = false, filter: (Class<*>) -> Boolean) = apply {
        superclass(interfaces)
        superclassFilter = filter
    }

    /**
     * Initializes the copied data from this condition to the new condition.
     * @param newSelf the new condition instance.
     */
    protected open fun initializeCopiedData(newSelf: MemberCondition<M, R, T>) {
        newSelf.name = name
        newSelf.nameCondition = nameCondition
        newSelf.modifiers.addAll(modifiers)
        newSelf.modifiersNot.addAll(modifiersNot)
        newSelf.modifiersCondition = modifiersCondition
        newSelf.isSynthetic = isSynthetic
        newSelf.isSyntheticNot = isSyntheticNot
        newSelf.annotations.addAll(annotations)
        newSelf.annotationsNot.addAll(annotationsNot)
        newSelf.annotationsCondition = annotationsCondition
        newSelf.annotationsByTypeCondition = annotationsByTypeCondition
        newSelf.genericString = genericString
        newSelf.genericStringCondition = genericStringCondition
        newSelf.superclassMode = superclassMode
        newSelf.superclassFilter = superclassFilter
        newSelf.emptyConditions.addAll(emptyConditions)
    }

    /**
     * Merges the data set in the [other] condition into this condition.
     *
     * Called by the core module through its compile-time declaration.
     * @param other the other condition instance to merge from.
     */
    @Suppress("unused")
    @JvmSynthetic
    @JvmName($$"initializeMergedData$$${AndroidProperties.PROJECT_KAVAREF_CORE_COMPILER_MODULE_NAME}")
    internal fun initializeMergedData(other: MemberCondition<M, R, T>) = initializeMergedConditions(other)

    /**
     * Merges the condition values from [other].
     * @param other the condition to merge from.
     */
    @JvmSynthetic
    internal open fun initializeMergedConditions(other: MemberCondition<M, R, T>) {
        other.name?.let { name = it }
        other.nameCondition?.let { nameCondition = it }
        other.modifiers.takeIf { it.isNotEmpty() }?.let {
            modifiers.clear()
            modifiers.addAll(it)
        }
        other.modifiersNot.takeIf { it.isNotEmpty() }?.let {
            modifiersNot.clear()
            modifiersNot.addAll(it)
        }
        other.modifiersCondition?.let { modifiersCondition = it }
        other.isSynthetic?.let { isSynthetic = it }
        other.isSyntheticNot?.let { isSyntheticNot = it }
        other.annotations.takeIf { it.isNotEmpty() }?.let {
            annotations.clear()
            annotations.addAll(it)
        }
        other.annotationsNot.takeIf { it.isNotEmpty() }?.let {
            annotationsNot.clear()
            annotationsNot.addAll(it)
        }
        other.annotationsCondition?.let { annotationsCondition = it }
        other.annotationsByTypeCondition?.let { annotationsByTypeCondition = it }
        other.genericString?.let { genericString = it }
        other.genericStringCondition?.let { genericStringCondition = it }
        superclassMode = maxOf(superclassMode, other.superclassMode)
        other.superclassFilter?.let { superclassFilter = it }
        emptyConditions.addAll(other.emptyConditions)
    }

    /**
     * Creates a copy of this condition.
     * @return [MemberCondition]<[M], [R], [T]>
     */
    abstract fun copy(): MemberCondition<M, R, T>

    /**
     * Builds the condition with the given [configuration].
     *
     * - Note: A configuration can only be assigned once. Conditions created by a scope already have one.
     *   Pass null to use the assigned configuration, or use [copy] to build with another configuration.
     * @param configuration the configuration to assign, or null to use the assigned configuration.
     * @return [List]<[R]>
     */
    @JvmOverloads
    open fun build(configuration: Configuration<T>? = null): List<R> =
        TODO("Implement the build function in a subclass.")

    /**
     * Gets the condition string map.
     * @return [Map]<[String], [Any] or null>
     */
    @get:JvmSynthetic
    internal open val conditionStringMap get() = mapOf(
        NAME to name,
        NAME_CONDITION to nameCondition,
        MODIFIERS to modifiers,
        MODIFIERS_NOT to modifiersNot,
        MODIFIERS_CONDITION to modifiersCondition,
        IS_SYNTHETIC to isSynthetic,
        IS_SYNTHETIC_NOT to isSyntheticNot,
        ANNOTATIONS to annotations,
        ANNOTATIONS_NOT to annotationsNot,
        ANNOTATIONS_CONDITION to annotationsCondition,
        ANNOTATIONS_BY_TYPE to annotationsByTypeCondition?.first,
        ANNOTATIONS_BY_TYPE_CONDITION to annotationsByTypeCondition?.second,
        EMPTY_ANNOTATIONS to emptyConditionOf(EMPTY_ANNOTATIONS),
        EMPTY_ANNOTATIONS_NOT to emptyConditionOf(EMPTY_ANNOTATIONS_NOT),
        GENERIC_STRING to genericString,
        GENERIC_STRING_CONDITION to genericStringCondition,
        SUPERCLASS_FILTER to superclassFilter
    )

    /**
     * Gets the display value of the empty condition [name].
     * @param name the name of the empty condition.
     * @return [Boolean] or null.
     */
    @JvmSynthetic
    internal fun emptyConditionOf(name: String) = true.takeIf { name in emptyConditions }

    companion object {
        const val NAME = "name"
        const val NAME_CONDITION = "nameCondition"
        const val MODIFIERS = "modifiers"
        const val MODIFIERS_NOT = "modifiersNot"
        const val MODIFIERS_CONDITION = "modifiersCondition"
        const val IS_SYNTHETIC = "isSynthetic"
        const val IS_SYNTHETIC_NOT = "isSyntheticNot"
        const val ANNOTATIONS = "annotations"
        const val ANNOTATIONS_NOT = "annotationsNot"
        const val ANNOTATIONS_CONDITION = "annotationsCondition"
        const val ANNOTATIONS_BY_TYPE = "annotationsByType"
        const val ANNOTATIONS_BY_TYPE_CONDITION = "annotationsByTypeCondition"
        const val EMPTY_ANNOTATIONS = "emptyAnnotations"
        const val EMPTY_ANNOTATIONS_NOT = "emptyAnnotationsNot"
        const val GENERIC_STRING = "genericString"
        const val GENERIC_STRING_CONDITION = "genericStringCondition"
        const val SUPERCLASS_FILTER = "superclassFilter"
    }

    /**
     * Sets the given [configuration] if this condition has no configuration assigned.
     * @param configuration the configuration to set.
     * @throws IllegalStateException if this condition already has a configuration assigned.
     */
    protected fun checkAndSetConfiguration(configuration: Configuration<T>) {
        check(this.configuration == null) {
            "Configuration already set for this condition \"$javaClass\" of \"${this.configuration}\". " +
                "To prevent problems, the configuration can only be set once in a condition, " +
                "otherwise use copy() to reuse the condition."
        }

        this.configuration = configuration
    }
}