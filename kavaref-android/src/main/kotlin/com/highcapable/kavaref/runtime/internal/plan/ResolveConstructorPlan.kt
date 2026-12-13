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
package com.highcapable.kavaref.runtime.internal.plan

import androidx.annotation.RestrictTo
import com.highcapable.kavaref.condition.ConstructorCondition
import com.highcapable.kavaref.condition.base.MemberCondition
import com.highcapable.kavaref.runtime.internal.ResolveContext
import com.highcapable.kavaref.runtime.internal.plan.base.ResolveExecutablePlan
import java.lang.reflect.Constructor

/**
 * Interprets constructor conditions without executing the resolve pipeline.
 * @param condition the constructor conditions to interpret.
 * @param configuration the shared configuration, which must not be null.
 */
@RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
internal class ResolveConstructorPlan<T : Any>(
    override val condition: ConstructorCondition<T>,
    configuration: MemberCondition.Configuration<T>?
) : ResolveExecutablePlan<T, Constructor<T>>(condition, configuration) {

    override fun filter(candidates: List<Constructor<T>>, context: ResolveContext) = candidates
        .asSequence()
        .baseFilters(context, condition)
        .executableFilters(context, condition)
        .toList()
}