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
 * This file is created by fankes on 2026/12/2.
 */
@file:Suppress("unused")
@file:JvmName("MemberResolverUtils")

package com.highcapable.kavaref.resolver.extension

import com.highcapable.kavaref.resolver.ConstructorResolver
import com.highcapable.kavaref.resolver.FieldResolver
import com.highcapable.kavaref.resolver.MethodResolver
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method

/**
 * Creates a new [FieldResolver] for this field without changing its accessibility or binding an instance.
 * @receiver the field to wrap.
 * @return [FieldResolver]<[Any]>
 */
fun Field.createResolver() = FieldResolver<Any>(this)

/**
 * Creates a new [MethodResolver] for this method without changing its accessibility or binding an instance.
 * @receiver the method to wrap.
 * @return [MethodResolver]<[Any]>
 */
fun Method.createResolver() = MethodResolver<Any>(this)

/**
 * Creates a new [ConstructorResolver] for this constructor without changing its accessibility.
 * @receiver the constructor to wrap.
 * @return [ConstructorResolver]<[T]>
 */
fun <T : Any> Constructor<T>.createResolver() = ConstructorResolver(this)