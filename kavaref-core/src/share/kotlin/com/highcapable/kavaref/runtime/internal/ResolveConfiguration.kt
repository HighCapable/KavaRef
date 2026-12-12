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
package com.highcapable.kavaref.runtime.internal

import androidx.annotation.RestrictTo
import com.highcapable.kavaref.resolver.processor.MemberProcessor
import com.highcapable.kavaref.runtime.annotation.InternalApi

/**
 * Configuration read by the common member filter.
 */
@InternalApi
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
interface ResolveConfiguration<T : Any> {

    /** The class where filtering starts. */
    val declaringClass: Class<T>

    /** The instance bound to method and field results. */
    val memberInstance: T?

    /** The member source, or null to use the current global source. */
    val processorResolver: MemberProcessor.Resolver?

    /** The configured superclass search mode. */
    val superclass: Superclass

    /** The current missing-member policy. */
    val optional: Optional

    /**
     * Missing-member policies.
     */
    enum class Optional {
        /** Throw when no member matches. */
        NO,

        /** Return no results and log a warning. */
        NOTICE,

        /** Return no results without filter logs. */
        SILENT
    }

    /**
     * Class hierarchy search modes.
     */
    enum class Superclass {
        /** Search only the starting class. */
        NO,

        /** Search the class chain, including `java.lang.Object`. */
        NORMAL,

        /** Search the class chain before its interfaces, with sub-interfaces first. */
        INCLUDE_INTERFACES
    }
}