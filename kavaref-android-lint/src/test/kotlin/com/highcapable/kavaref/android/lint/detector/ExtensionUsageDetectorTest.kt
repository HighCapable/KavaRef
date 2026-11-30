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
 * This file is created by fankes on 2026/11/27.
 */
@file:Suppress("UnusedReceiverParameter", "FunctionName")

package com.highcapable.kavaref.android.lint.detector

import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import org.junit.Test

class ExtensionUsageDetectorTest {

    private companion object {
        val EXTENSION_STUBS = kotlin(
            """
            package com.highcapable.kavaref.extension

            abstract class TypeRef<T>

            fun ArrayClass(type: Class<*>): Class<Any> = error("stub")
            fun String.toClass(loader: ClassLoader? = null, initialize: Boolean = false): Class<Any> = error("stub")
            fun <T : Any> String.toClass(loader: ClassLoader? = null, initialize: Boolean = false): Class<T> = error("stub")
            fun String.toClassOrNull(loader: ClassLoader? = null, initialize: Boolean = false): Class<Any>? = null
            fun <T : Any> String.toClassOrNull(loader: ClassLoader? = null, initialize: Boolean = false): Class<T>? = null
            inline fun <reified T : Any> classOf(primitiveType: Boolean = true): Class<T> = error("stub")
            infix fun <T : Any> Class<T>.isSubclassOf(superclass: Class<*>): Boolean = false
            infix fun <T : Any> Class<T>.isNotSubclassOf(superclass: Class<*>): Boolean = false
            val <T : Any> Class<T>.isPublic: Boolean get() = false
            """.trimIndent()
        )
    }

    /** Class loading suggestions skip unsupported casts, safe casts and explicit bootstrap loaders. */
    @Test
    fun classForNameSkipsInvalidCastTargetsSafeCastsAndBootstrapNullLoader() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Type

                    typealias NullableRunnable = Runnable?

                    @Suppress("UNCHECKED_CAST")
                    fun inspect(name: String) {
                        val star = Class.forName(name) as Class<*>
                        val covariant = Class.forName(name) as Class<out Runnable>
                        val contravariant = Class.forName(name) as Class<in Runnable>
                        val nullableArg = Class.forName(name) as Class<String?>
                        val nullableAlias = Class.forName(name) as Class<NullableRunnable>
                        val nothingArg = Class.forName(name) as Class<Nothing>
                        val nonClass = Class.forName(name) as Type
                        val safeCast = Class.forName(name) as? Class<Runnable>
                        val bootstrap = Class.forName(name, false, null)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectClean()
    }

    /** Class loading and array suggestions retain Kotlin receiver and cast syntax. */
    @Test
    fun classForNameAndArrayNewInstancePreserveKotlinSyntaxInFixes() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Array

                    class Anchor {
                        @Suppress("UNCHECKED_CAST")
                        fun inspect(name: String) {
                            val typed = Class.forName(name) as Class<Runnable>
                            val qualified = Class.forName(name) as java.lang.Class<Runnable>
                            val withLoader = Class.forName(name, false, this::class.java.classLoader)
                            val arrayType = Array.newInstance(this::class.java, 0).javaClass
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expect(
                """
                src/test/pkg/Anchor.kt:8: Hint: Can be replaced with name.toClass<Runnable>() [ReplaceWithKavaRefExtension]
                        val typed = Class.forName(name) as Class<Runnable>
                                    ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/Anchor.kt:9: Hint: Can be replaced with name.toClass<Runnable>() [ReplaceWithKavaRefExtension]
                        val qualified = Class.forName(name) as java.lang.Class<Runnable>
                                        ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/Anchor.kt:10: Hint: Can be replaced with name.toClass(this::class.java.classLoader, false) [ReplaceWithKavaRefExtension]
                        val withLoader = Class.forName(name, false, this::class.java.classLoader)
                                         ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/Anchor.kt:11: Hint: Can be replaced with ArrayClass(this::class.java) [ReplaceWithKavaRefExtension]
                        val arrayType = Array.newInstance(this::class.java, 0).javaClass
                                        ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                0 errors, 0 warnings, 4 hints
                """.trimIndent()
            )
    }

    /** Array class fixes preserve inferred and explicit return types without extra casts. */
    @Test
    fun arrayClassFixesPreserveExpressionTypes() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Array

                    fun inferred(type: Class<*>) = Array.newInstance(type, 0).javaClass
                    fun explicit(type: Class<*>): Class<Any> = Array.newInstance(type, 0).javaClass
                    fun nonEmpty(type: Class<*>) = Array.newInstance(type, 1).javaClass
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expect(
                """
                src/test/pkg/test.kt:5: Hint: Can be replaced with ArrayClass(type) [ReplaceWithKavaRefExtension]
                fun inferred(type: Class<*>) = Array.newInstance(type, 0).javaClass
                                               ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/test.kt:6: Hint: Can be replaced with ArrayClass(type) [ReplaceWithKavaRefExtension]
                fun explicit(type: Class<*>): Class<Any> = Array.newInstance(type, 0).javaClass
                                                           ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                0 errors, 0 warnings, 2 hints
                """.trimIndent()
            )
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 5: Replace with 'ArrayClass':
                @@ -2,0 +3 @@
                +import com.highcapable.kavaref.extension.ArrayClass
                @@ -5 +6 @@
                -fun inferred(type: Class<*>) = Array.newInstance(type, 0).javaClass
                +fun inferred(type: Class<*>) = ArrayClass(type)
                Fix for src/test/pkg/test.kt line 6: Replace with 'ArrayClass':
                @@ -2,0 +3 @@
                +import com.highcapable.kavaref.extension.ArrayClass
                @@ -6 +7 @@
                -fun explicit(type: Class<*>): Class<Any> = Array.newInstance(type, 0).javaClass
                +fun explicit(type: Class<*>): Class<Any> = ArrayClass(type)
                """.trimIndent()
            )
    }

    /** Class literal suggestions skip Nothing and generic inner classes but include static nested classes. */
    @Test
    fun classOfSkipsNothingAndInnerClassOfGenericOuterButReportsStaticNested() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    typealias NoReturn = Nothing

                    class Outer<T> {
                        inner class Inner
                        class Nested
                    }

                    fun inspect() {
                        val nothingClass = Nothing::class.java
                        val nothingAlias = NoReturn::class.java
                        val innerClass = Outer.Inner::class.java
                        val nestedClass = Outer.Nested::class.java
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expect(
                """
                src/test/pkg/Outer.kt:14: Hint: Can be replaced with classOf<Outer.Nested>() [ReplaceWithKavaRefExtension]
                    val nestedClass = Outer.Nested::class.java
                                      ~~~~~~~~~~~~~~~~~~~~~~~~
                0 errors, 0 warnings, 1 hint
                """.trimIndent()
            )
    }

    /** Assignability fixes add parentheses when nested inside infix expressions. */
    @Test
    fun isAssignableFromWrapsInfixReplacementInsideInfixParents() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(superType: Class<*>, sub: Class<*>, flag: Boolean) {
                        val pair = "matched" to superType.isAssignableFrom(sub)
                        val masked = flag and !superType.isAssignableFrom(sub)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expect(
                """
                src/test/pkg/test.kt:4: Hint: Can be replaced with (sub isSubclassOf superType) [ReplaceWithKavaRefExtension]
                    val pair = "matched" to superType.isAssignableFrom(sub)
                                            ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/test.kt:5: Hint: Can be replaced with (sub isNotSubclassOf superType) [ReplaceWithKavaRefExtension]
                    val masked = flag and !superType.isAssignableFrom(sub)
                                          ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                0 errors, 0 warnings, 2 hints
                """.trimIndent()
            )
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 4: Replace with 'isSubclassOf':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.isSubclassOf
                @@ -4 +5 @@
                -    val pair = "matched" to superType.isAssignableFrom(sub)
                +    val pair = "matched" to (sub isSubclassOf superType)
                Fix for src/test/pkg/test.kt line 5: Replace with 'isNotSubclassOf':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.isNotSubclassOf
                @@ -5 +6 @@
                -    val masked = flag and !superType.isAssignableFrom(sub)
                +    val masked = flag and (sub isNotSubclassOf superType)
                """.trimIndent()
            )
    }

    /** Modifier suggestions skip Class interface checks while reporting supported public checks. */
    @Test
    fun modifierIsInterfaceOnClassIsSkippedWhileSupportedModifierIsReported() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Modifier

                    fun inspect(clazz: Class<*>) {
                        val iface = Modifier.isInterface(clazz.modifiers)
                        val pub = Modifier.isPublic(clazz.modifiers)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expect(
                """
                src/test/pkg/test.kt:7: Hint: Can be replaced with clazz.isPublic [ReplaceWithKavaRefExtension]
                    val pub = Modifier.isPublic(clazz.modifiers)
                              ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                0 errors, 0 warnings, 1 hint
                """.trimIndent()
            )
    }
}