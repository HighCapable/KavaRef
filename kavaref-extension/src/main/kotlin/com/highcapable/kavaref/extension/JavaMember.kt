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
 * This file is created by fankes on 2025/5/31.
 */
@file:Suppress("unused")
@file:JvmName("MemberUtils")

package com.highcapable.kavaref.extension

import java.lang.reflect.AccessibleObject
import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Member
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * A flag to indicate whether the [AccessibleObject.trySetAccessible] method
 * is supported in the current environment.
 */
@Volatile
private var isTrySetAccessibleSupported = true

/**
 * Makes the [Member] that extends [AccessibleObject] accessible.
 *
 * If it is already accessible, it returns directly without checking again.
 * @receiver the [Member] to be made accessible.
 * @param onFailure called once on failure, with the exception from the final attempt or null if none was thrown.
 * @return [Boolean]
 */
@JvmOverloads
fun Member.makeAccessible(onFailure: ((Throwable?) -> Unit)? = null): Boolean {
    fun failed(cause: Throwable?): Boolean {
        onFailure?.invoke(cause)
        return false
    }

    val member = this as? AccessibleObject ?: return failed(null)
    // Avoid calling trySetAccessible every time, it checks the caller on each call.
    @Suppress("DEPRECATION")
    if (member.isAccessible) return true

    fun doAccessible() = runCatching {
        @Suppress("DEPRECATION")
        member.isAccessible = true
    }.onFailure { onFailure?.invoke(it) }.isSuccess

    if (!isTrySetAccessibleSupported) return doAccessible()

    val accessible = runCatching { member.trySetAccessible() }.getOrElse {
        isTrySetAccessibleSupported = false
        return doAccessible()
    }
    return accessible || failed(null)
}

// region Member extension properties for checking modifiers

/**
 * Checks if the [Member] is public.
 * @see Modifier.isPublic
 * @receiver the [Member] to be checked.
 * @return `true` if the [Member] is public, `false` otherwise.
 */
val Member.isPublic get() = Modifier.isPublic(sourceModifiers)

/**
 * Checks if the [Member] is private.
 * @see Modifier.isPrivate
 * @receiver the [Member] to be checked.
 * @return `true` if the [Member] is private, `false` otherwise.
 */
val Member.isPrivate get() = Modifier.isPrivate(sourceModifiers)

/**
 * Checks if the [Member] is protected.
 * @see Modifier.isProtected
 * @receiver the [Member] to be checked.
 * @return `true` if the [Member] is protected, `false` otherwise.
 */
val Member.isProtected get() = Modifier.isProtected(sourceModifiers)

// endregion

// region Field extension properties for checking modifiers

/**
 * Checks if the [Field] is static.
 * @see Modifier.isStatic
 * @receiver the [Field] to be checked.
 * @return [Boolean]
 */
val Field.isStatic get() = Modifier.isStatic(modifiers)

/**
 * Checks if the [Field] is final.
 * @see Modifier.isFinal
 * @receiver the [Field] to be checked.
 * @return [Boolean]
 */
val Field.isFinal get() = Modifier.isFinal(modifiers)

/**
 * Checks if the [Field] is volatile.
 * @see Modifier.isVolatile
 * @receiver the [Field] to be checked.
 * @return [Boolean]
 */
val Field.isVolatile get() = Modifier.isVolatile(modifiers)

/**
 * Checks if the [Field] is transient.
 * @see Modifier.isTransient
 * @receiver the [Field] to be checked.
 * @return [Boolean]
 */
val Field.isTransient get() = Modifier.isTransient(modifiers)

// endregion

// region Method extension properties for checking modifiers

/**
 * Checks if the [Method] is static.
 * @see Modifier.isStatic
 * @receiver the [Method] to be checked.
 * @return [Boolean]
 */
val Method.isStatic get() = Modifier.isStatic(modifiers)

/**
 * Checks if the [Method] is final.
 * @see Modifier.isFinal
 * @receiver the [Method] to be checked.
 * @return [Boolean]
 */
val Method.isFinal get() = Modifier.isFinal(modifiers)

/**
 * Checks if the [Method] is synchronized.
 * @see Modifier.isSynchronized
 * @receiver the [Method] to be checked.
 * @return [Boolean]
 */
val Method.isSynchronized get() = Modifier.isSynchronized(modifiers)

/**
 * Checks if the [Method] is native.
 * @see Modifier.isNative
 * @receiver the [Method] to be checked.
 * @return [Boolean]
 */
val Method.isNative get() = Modifier.isNative(modifiers)

/**
 * Checks if the [Method] is abstract.
 * @see Modifier.isAbstract
 * @receiver the [Method] to be checked.
 * @return [Boolean]
 */
val Method.isAbstract get() = Modifier.isAbstract(modifiers)

// endregion

// region Deprecated properties for backward compatibility

/** Checks if the [Member] is static. */
@Deprecated(
    message = "Use Method.isStatic or Field.isStatic instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> (member is Method && member.isStatic) || (member is Field && member.isStatic) }",
        "java.lang.reflect.Method", "java.lang.reflect.Field", "com.highcapable.kavaref.extension.isStatic"
    )
)
val Member.isStatic get() = Modifier.isStatic(sourceModifiers)

/** Checks if the [Member] is final. */
@Deprecated(
    message = "Use Method.isFinal or Field.isFinal instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> (member is Method && member.isFinal) || (member is Field && member.isFinal) }",
        "java.lang.reflect.Method", "java.lang.reflect.Field", "com.highcapable.kavaref.extension.isFinal"
    )
)
val Member.isFinal get() = Modifier.isFinal(sourceModifiers)

/** Checks if the [Member] is synchronized. */
@Deprecated(
    message = "Use Method.isSynchronized instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> member is Method && member.isSynchronized }",
        "java.lang.reflect.Method", "com.highcapable.kavaref.extension.isSynchronized"
    )
)
val Member.isSynchronized get() = Modifier.isSynchronized(sourceModifiers)

/** Checks if the [Member] is volatile. */
@Deprecated(
    message = "Use Field.isVolatile instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> member is Field && member.isVolatile }",
        "java.lang.reflect.Field", "com.highcapable.kavaref.extension.isVolatile"
    )
)
val Member.isVolatile get() = Modifier.isVolatile(sourceModifiers)

/** Checks if the [Member] is transient. */
@Deprecated(
    message = "Use Field.isTransient instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> member is Field && member.isTransient }",
        "java.lang.reflect.Field", "com.highcapable.kavaref.extension.isTransient"
    )
)
val Member.isTransient get() = Modifier.isTransient(sourceModifiers)

/** Checks if the [Member] is native. */
@Deprecated(
    message = "Use Method.isNative instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> member is Method && member.isNative }",
        "java.lang.reflect.Method", "com.highcapable.kavaref.extension.isNative"
    )
)
val Member.isNative get() = Modifier.isNative(sourceModifiers)

/** Checks if the [Member] is an interface. */
@Deprecated(message = "This modifier is not applicable to members.")
val Member.isInterface get() = Modifier.isInterface(sourceModifiers)

/** Checks if the [Member] is abstract. */
@Deprecated(
    message = "Use Method.isAbstract instead.",
    replaceWith = ReplaceWith(
        "this.let { member -> member is Method && member.isAbstract }",
        "java.lang.reflect.Method", "com.highcapable.kavaref.extension.isAbstract"
    )
)
val Member.isAbstract get() = Modifier.isAbstract(sourceModifiers)

/** Checks if the [Member] is strict. */
@Deprecated(message = "This modifier is not applicable to all member types.")
val Member.isStrict get() = Modifier.isStrict(sourceModifiers)

// endregion

/**
 * Gets the source-level modifiers of [Member].
 *
 * The JVM reuses some modifier bits for bridge and varargs methods,
 * so they are masked out by the member type to avoid false matches.
 * @return [Int]
 */
private val Member.sourceModifiers get() = modifiers and when (this) {
    is Method -> Modifier.methodModifiers()
    is Constructor<*> -> Modifier.constructorModifiers()
    is Field -> Modifier.fieldModifiers()
    else -> modifiers
}