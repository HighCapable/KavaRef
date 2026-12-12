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
@file:Suppress("unused")

package com.highcapable.kavaref.condition

import com.highcapable.kavaref.condition.base.ExecutableCondition
import com.highcapable.kavaref.resolver.ConstructorResolver
import java.lang.reflect.Constructor

/**
 * Compile-time declaration of constructor conditions.
 */
class ConstructorCondition<T : Any> : ExecutableCondition<Constructor<T>, ConstructorResolver<T>, T>() {

    override fun copy(): ConstructorCondition<T> = error("Stub!")

    override fun build(configuration: Configuration<T>?): List<ConstructorResolver<T>> = error("Stub!")
}