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
package com.highcapable.kavaref.resolver.processor

import com.highcapable.kavaref.runtime.KavaRefRuntime
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * Configures the member source used during resolution.
 */
object MemberProcessor {

    /**
     * Global [Resolver] used by KavaRef to resolve members.
     *
     * You can change this resolver to use a custom member resolver, which will affect global behavior.
     */
    @Volatile
    @JvmStatic
    var globalResolver: Resolver = Resolver()

    /**
     * Resolver class for resolving members.
     *
     * Provides methods to resolve fields, methods, and constructors of a class.
     *
     * You can inherit this class to implement a custom member parser,
     * and override the [getDeclaredFields], [getDeclaredMethods] and
     * [getDeclaredConstructors] methods to implement custom member resolution logic.
     */
    open class Resolver {

        /**
         * Resolves fields of the specified class [T].
         * @param declaringClass the class to resolve fields from.
         * @return [List]<[Field]>
         */
        open fun <T : Any> getDeclaredFields(declaringClass: Class<T>): List<Field> =
            runCatching { declaringClass.declaredFields.toList() }.onFailure {
                KavaRefRuntime.warn("Failed to get declared fields in $declaringClass because an exception was thrown", it)
            }.getOrNull() ?: emptyList()

        /**
         * Resolves methods of the specified class [T].
         * @param declaringClass the class to resolve methods from.
         * @return [List]<[Method]>
         */
        open fun <T : Any> getDeclaredMethods(declaringClass: Class<T>): List<Method> =
            runCatching { declaringClass.declaredMethods.toList() }.onFailure {
                KavaRefRuntime.warn("Failed to get declared methods in $declaringClass because an exception was thrown", it)
            }.getOrNull() ?: emptyList()

        /**
         * Resolves constructors of the specified class [T].
         * @param declaringClass the class to resolve constructors from.
         * @return [List]<[Constructor]<[T]>>
         */
        open fun <T : Any> getDeclaredConstructors(declaringClass: Class<T>): List<Constructor<T>> =
            runCatching { declaringClass.declaredConstructors.filterIsInstance<Constructor<T>>() }.onFailure {
                KavaRefRuntime.warn("Failed to get declared constructors in $declaringClass because an exception was thrown", it)
            }.getOrNull() ?: emptyList()
    }
}