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
@file:Suppress("unused", "UNUSED_PARAMETER", "UnusedReceiverParameter")

package com.highcapable.kavaref.condition.base

import com.highcapable.kavaref.generated.StubProperties
import com.highcapable.kavaref.resolver.base.MemberResolver
import com.highcapable.kavaref.resolver.processor.MemberProcessor
import java.lang.reflect.Member

/**
 * Compile-time declaration of member conditions.
 */
abstract class MemberCondition<M : Member, R : MemberResolver<M, T, *>, T : Any> {

    /**
     * Compile-time declaration of the shared condition configuration.
     */
    data class Configuration<T : Any>(
        val declaringClass: Class<T>,
        val memberInstance: T? = null,
        var processorResolver: MemberProcessor.Resolver? = null,
        var superclass: Superclass = Superclass.NO,
        var optional: Optional = Optional.NO
    ) {

        enum class Optional { NO, NOTICE, SILENT }
        enum class Superclass { NO, NORMAL, INCLUDE_INTERFACES }

        companion object {

            @JvmStatic
            @JvmOverloads
            fun <T : Any> Class<T>.createConfiguration(
                memberInstance: T? = null,
                processorResolver: MemberProcessor.Resolver? = null,
                superclass: Superclass = Superclass.NO,
                optional: Optional = Optional.NO
            ): Configuration<T> = error("Stub!")
        }
    }

    @get:JvmSynthetic
    @set:JvmSynthetic
    @get:JvmName($$"getConfiguration$$${StubProperties.PROJECT_KAVAREF_CORE_COMPILER_MODULE_NAME}")
    @set:JvmName($$"setConfiguration$$${StubProperties.PROJECT_KAVAREF_CORE_COMPILER_MODULE_NAME}")
    var configuration: Configuration<T>?
        get() = error("Stub!")
        set(value) = error("Stub!")

    @JvmSynthetic
    @JvmName($$"initializeMergedData$$${StubProperties.PROJECT_KAVAREF_CORE_COMPILER_MODULE_NAME}")
    fun initializeMergedData(other: MemberCondition<M, R, T>): Unit = error("Stub!")

    abstract fun copy(): MemberCondition<M, R, T>

    @JvmOverloads
    open fun build(configuration: Configuration<T>? = null): List<R> = error("Stub!")
}