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
package com.highcapable.kavaref.runtime.internal.matching

import androidx.annotation.RestrictTo
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher
import com.highcapable.kavaref.condition.matcher.extension.matchesAll
import com.highcapable.kavaref.condition.type.VagueType
import com.highcapable.kavaref.extension.classOf
import com.highcapable.kavaref.runtime.annotation.InternalApi
import com.highcapable.kavaref.runtime.internal.ResolveContext
import java.lang.reflect.Type
import kotlin.reflect.KClass

/**
 * Common fixed-type and annotation matching used by platform interpreters.
 */
@InternalApi
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
object ResolveMatching {

    /**
     * Checks ordered erased types, including position placeholders.
     * @param context the context used to resolve fixed type inputs.
     * @param conditionKey the expected types in parameter or exception order.
     * @param typesValue the actual erased types in declaration order.
     * @return [Boolean]
     */
    fun compareElementTypes(
        context: ResolveContext,
        conditionKey: Collection<Any>,
        typesValue: List<Class<*>>
    ): Boolean {
        // If size is different at first, return false.
        if (conditionKey.size != typesValue.size) return false

        var index = 0
        conditionKey.forEach { conditionType ->
            val target = typesValue[index++]
            val expected = typeClass(conditionType, context)

            if (expected != classOf<VagueType>() && target != expected) return false
        }

        return true
    }

    /**
     * Negates ordered type matching without matching unresolved names.
     * @param context the context used to resolve fixed type inputs.
     * @param conditionKey the expected types in parameter or exception order.
     * @param typesValue the actual erased types in declaration order.
     * @return [Boolean]
     */
    fun compareElementTypesNot(
        context: ResolveContext,
        conditionKey: Collection<Any>,
        typesValue: List<Class<*>>
    ) = !conditionKey.hasUnresolvedType(context) && !compareElementTypes(context, conditionKey, typesValue)

    /**
     * Checks annotation sets or position-aligned annotation groups.
     * @param context the context used to resolve annotation types.
     * @param conditionKey the expected annotation types, independent of order.
     * @param annotations the actual annotation types.
     * @return [Boolean]
     */
    fun compareAnnotationTypes(
        context: ResolveContext,
        conditionKey: Collection<Any>,
        annotations: List<Class<*>>
    ): Boolean {
        // The order of annotations is not defined, compare them as a set.
        val expected = conditionKey.mapTo(mutableSetOf()) { typeClass(it, context) }
        return if (expected.remove(classOf<VagueType>())) annotations.containsAll(expected)
        else conditionKey.size == annotations.size && expected == annotations.toSet()
    }

    /**
     * Negates annotation matching without matching unresolved names.
     * @param context the context used to resolve annotation types.
     * @param conditionKey the expected annotation types, independent of order.
     * @param annotations the actual annotation types.
     * @return [Boolean]
     */
    fun compareAnnotationTypesNot(
        context: ResolveContext,
        conditionKey: Collection<Any>,
        annotations: List<Class<*>>
    ) = !conditionKey.hasUnresolvedType(context) && !compareAnnotationTypes(context, conditionKey, annotations)

    /**
     * Checks annotation sets or position-aligned annotation groups.
     * @param context the context used to resolve annotation types.
     * @param conditionKey the expected annotation groups in declaration order.
     * @param annotations the actual annotation type groups in declaration order.
     * @return [Boolean]
     */
    @JvmName("compareAnnotationTypesMultiple")
    fun compareAnnotationTypes(
        context: ResolveContext,
        conditionKey: Collection<Collection<Any>>,
        annotations: List<List<Class<*>>>
    ) = conditionKey.size == annotations.size && conditionKey.zip(annotations).all { [key, value] ->
        compareAnnotationTypes(context, key, value)
    }

    /**
     * Negates annotation matching without matching unresolved names.
     * @param context the context used to resolve annotation types.
     * @param conditionKey the expected annotation groups in declaration order.
     * @param annotations the actual annotation type groups in declaration order.
     * @return [Boolean]
     */
    @JvmName("compareAnnotationTypesNotMultiple")
    fun compareAnnotationTypesNot(
        context: ResolveContext,
        conditionKey: Collection<Collection<Any>>,
        annotations: List<List<Class<*>>>
    ) = conditionKey.none { it.hasUnresolvedType(context) } && !compareAnnotationTypes(context, conditionKey, annotations)

    /**
     * Checks the ordered generic type matchers.
     * @param conditionKey the expected matchers in declaration order.
     * @param typesValue the actual generic types in declaration order.
     * @return [Boolean]
     */
    fun compareMatcherTypes(conditionKey: Collection<TypeMatcher>, typesValue: List<Type>) =
        typesValue.matchesAll(conditionKey.toList())

    /**
     * Resolves a declaration annotation type, or null for an optional missing name.
     * @param value the annotation instance, class, Kotlin class or binary class name.
     * @param context the context used to resolve annotation type names.
     * @return [Class]<out [Annotation]> or null for an optional missing name.
     */
    fun annotationClass(value: Any, context: ResolveContext): Class<out Annotation>? {
        if (value is String && context.isOptional && context.resolveType(value).isFailure) return null

        val type = if (value is Annotation) value.annotationClass.java else typeClass(value, context)
        require(type.isAnnotation) {
            "Not an annotation type: $type"
        }
        return type.asSubclass(classOf<Annotation>())
    }

    /**
     * Resolves a fixed type input using the current execution context.
     * @param value the class, Kotlin class, binary class name or type placeholder.
     * @param context the context used to resolve type names.
     * @param noVague the condition description used to reject [VagueType], or null to allow it.
     * @return [Class]<*> or a non-matching sentinel for an optional missing name.
     */
    fun typeClass(value: Any, context: ResolveContext, noVague: String? = null): Class<*> {
        fun Class<*>.parseVagueType() =
            if (this == classOf<VagueType>())
                noVague?.let { error("VagueType is not supported for \"$it\"") } ?: this
            else this

        return when (value) {
            is Class<*> -> value
            is KClass<*> -> value.java
            is String -> if (!context.isOptional)
                context.resolveType(value).getOrThrow()
            // If enabled optional mode, use a non-match sentinel when not found so unresolved strings fail closed.
            else context.resolveType(value).getOrNull() ?: classOf<UnresolvedTypeSentinel>()
            is VagueType -> value.javaClass
            else -> error("Unsupported type: $value, the supported types are Class, KClass, String and VagueType")
        }.parseVagueType()
    }

    private fun Collection<Any>.hasUnresolvedType(context: ResolveContext) =
        context.isOptional && any { it is String && context.resolveType(it).isFailure }

    private class UnresolvedTypeSentinel
}