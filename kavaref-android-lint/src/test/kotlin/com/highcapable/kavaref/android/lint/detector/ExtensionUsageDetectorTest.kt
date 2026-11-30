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

import com.android.tools.lint.checks.infrastructure.TestFiles.java
import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import com.android.tools.lint.detector.api.Severity
import org.junit.Assert
import org.junit.Test

class ExtensionUsageDetectorTest {

    private companion object {
        val EXTENSION_STUBS = kotlin(
            """
            package com.highcapable.kavaref.extension

            import java.lang.reflect.Field
            import java.lang.reflect.Member
            import java.lang.reflect.Method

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
            val <T : Any> Class<T>.isPrivate: Boolean get() = false
            val <T : Any> Class<T>.isProtected: Boolean get() = false
            val <T : Any> Class<T>.isStatic: Boolean get() = false
            val <T : Any> Class<T>.isFinal: Boolean get() = false
            val <T : Any> Class<T>.isAbstract: Boolean get() = false
            val Member.isPublic: Boolean get() = false
            val Member.isPrivate: Boolean get() = false
            val Member.isProtected: Boolean get() = false
            val Field.isStatic: Boolean get() = false
            val Field.isFinal: Boolean get() = false
            val Field.isVolatile: Boolean get() = false
            val Field.isTransient: Boolean get() = false
            val Method.isStatic: Boolean get() = false
            val Method.isFinal: Boolean get() = false
            val Method.isSynchronized: Boolean get() = false
            val Method.isNative: Boolean get() = false
            val Method.isAbstract: Boolean get() = false
            """.trimIndent()
        )
    }

    /** Class loading hints remain available for unsupported casts and bootstrap loaders without offering fixes. */
    @Test
    fun classForNameHintsCoverUnsupportedCastsAndBootstrapNullLoader() {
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
            .expectCount(9, Severity.INFORMATIONAL)
            .expectFixDiffs("")
    }

    /** Class loading fixes retain typed casts, receiver syntax and argument order. */
    @Test
    fun classForNameFixesPreserveKotlinSyntax() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.extension.toClass

                    fun inspect(name: String, loader: ClassLoader, initialize: Boolean) {
                        val typed = Class.forName(name, true, loader) as Class<Runnable>
                        val ordinary = Class.forName(name, false, loader)
                        val nested = (Class.forName(name, initialize, loader)).name
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(3, Severity.INFORMATIONAL)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg

                import com.highcapable.kavaref.extension.toClass

                fun inspect(name: String, loader: ClassLoader, initialize: Boolean) {
                    val typed = name.toClass<Runnable>(initialize = true, loader = loader)
                    val ordinary = name.toClass(initialize = false, loader = loader)
                    val nested = (name.toClass(initialize = initialize, loader = loader)).name
                }
                """.trimIndent()
            ),
            fixedSources
        )
    }

    /** Single-argument loading hints introduce the class loading extension without offering a fix. */
    @Test
    fun classForNameDiscoveryHintsIntroduceExtension() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(name: String) = Class.forName(name)
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectContains("Consider using String.toClass()")
            .expectCount(1, Severity.INFORMATIONAL)
            .expectFixDiffs("")
    }

    /** Nullable, bootstrap and platform loaders receive discovery hints rather than automatic migration. */
    @Test
    fun classForNameUnknownLoadersHaveNoFix() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(name: String, loader: ClassLoader?, type: Class<*>) {
                        Class.forName(name, true, null)
                        Class.forName(name, false, (null))
                        Class.forName(name, true, loader)
                        Class.forName(name, false, type.classLoader)
                        Class.forName(name, false, Thread.currentThread().contextClassLoader)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(5, Severity.INFORMATIONAL)
            .expectContains("Consider using String.toClass()")
            .expectFixDiffs("")
    }

    /** Direct loading fixes keep all side-effecting argument expressions in their original order. */
    @Test
    fun classForNameFixPreservesArgumentEvaluation() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun name(): String = error("name")
                    fun initialize(): Boolean = error("initialize")
                    fun loader(): ClassLoader = error("loader")
                    fun inspect() = Class.forName(name(), initialize(), loader())
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 6: Replace with 'toClass':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.toClass
                @@ -6 +7 @@
                -fun inspect() = Class.forName(name(), initialize(), loader())
                +fun inspect() = name().toClass(initialize = initialize(), loader = loader())
                """.trimIndent()
            )
    }

    /** Nullable loading fixes accept stable values without moving throwing arguments outside the catch. */
    @Test
    fun classForNameOrNullFixUsesStableArguments() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(name: String, initialize: Boolean, loader: ClassLoader) =
                        runCatching { Class.forName(name, initialize, loader) }.getOrNull()
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 4: Replace with 'toClassOrNull':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.toClassOrNull
                @@ -4 +5 @@
                -    runCatching { Class.forName(name, initialize, loader) }.getOrNull()
                +    name.toClassOrNull(initialize = initialize, loader = loader)
                """.trimIndent()
            )
    }

    /** Throwing and computed arguments stay within runCatching when suggesting nullable loading. */
    @Test
    fun classForNameOrNullComputedArgumentsHaveNoFix() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    val computed: String get() = error("name")
                    fun name(): String = error("name")
                    fun flag(): Boolean = error("flag")
                    fun loader(): ClassLoader = error("loader")
                    fun inspect(name: String, initialize: Boolean, loader: ClassLoader, nullable: ClassLoader?) {
                        runCatching { Class.forName(name) }.getOrNull()
                        runCatching { Class.forName(name(), initialize, loader) }.getOrNull()
                        runCatching { Class.forName(computed, initialize, loader) }.getOrNull()
                        runCatching { Class.forName(name, flag(), loader) }.getOrNull()
                        runCatching { Class.forName(name, initialize, loader()) }.getOrNull()
                        runCatching { Class.forName(name, initialize, nullable!!) }.getOrNull()
                        runCatching { Class.forName(name, initialize, loader as ClassLoader) }.getOrNull()
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(7, Severity.INFORMATIONAL)
            .expectContains("Consider using String.toClassOrNull()")
            .expectFixDiffs("")
    }

    /** Platform class names are not moved to a non-null extension receiver automatically. */
    @Test
    fun classForNamePlatformNameHasNoFix() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                java(
                    """
                    package test.pkg;
                    public class Names {
                        public static String name() { return null; }
                    }
                    """.trimIndent()
                ),
                kotlin(
                    """
                    package test.pkg

                    fun inspect(loader: ClassLoader) = Class.forName(Names.name(), false, loader)
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectFixDiffs("")
    }

    /** Custom functions named runCatching are not replaced with nullable class loading. */
    @Test
    fun classForNameCustomRunCatchingKeepsItsWrapper() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    class Box(val value: Class<*>) {
                        fun getOrNull() = value
                    }
                    fun runCatching(block: () -> Class<*>) = Box(block())
                    fun inspect(name: String) = runCatching { Class.forName(name) }.getOrNull()
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectContains("Consider using String.toClass()")
            .expectFixDiffs("")
    }

    /** Stable local values support nullable fixes while delegated and late-initialized reads stay caught. */
    @Test
    fun classForNameOrNullLocalReadsRespectExceptionBoundaries() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(name: String, loader: ClassLoader) {
                        val localName = name
                        val localLoader = loader
                        val initialize = false
                        runCatching { Class.forName(localName, initialize, localLoader) }.getOrNull()
                        val delegated by lazy { name }
                        runCatching { Class.forName(delegated, initialize, localLoader) }.getOrNull()
                        lateinit var lateName: String
                        runCatching { Class.forName(lateName, initialize, localLoader) }.getOrNull()
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(3, Severity.INFORMATIONAL)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 7: Replace with 'toClassOrNull':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.toClassOrNull
                @@ -7 +8 @@
                -    runCatching { Class.forName(localName, initialize, localLoader) }.getOrNull()
                +    localName.toClassOrNull(initialize = initialize, loader = localLoader)
                """.trimIndent()
            )
    }

    /** Property getters and platform Boolean unboxing remain within nullable loading's catch. */
    @Test
    fun classForNameOrNullPropertiesAndPlatformFlagsHaveNoFix() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                java(
                    """
                    package test.pkg;
                    public class Flags {
                        public static Boolean flag() { return null; }
                    }
                    """.trimIndent()
                ),
                kotlin(
                    """
                    package test.pkg

                    class Holder(val name: String, val loader: ClassLoader) {
                        fun inspect() {
                            runCatching { Class.forName(name, true, loader) }.getOrNull()
                        }
                    }
                    fun inspect(name: String, loader: ClassLoader) {
                        val flag = Flags.flag()
                        runCatching { Class.forName(name, flag, loader) }.getOrNull()
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(2, Severity.INFORMATIONAL)
            .expectFixDiffs("")
    }

    /** Custom getOrNull extensions do not turn a standard Result into a nullable loading replacement. */
    @Test
    fun classForNameCustomGetOrNullKeepsItsWrapper() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun <T> Result<T>.getOrNull(marker: Boolean = true): T? = error("custom")
                    fun inspect(name: String) = runCatching { Class.forName(name) }.getOrNull(true)
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectContains("Consider using String.toClass()")
            .expectFixDiffs("")
    }

    /** Explicit returns inside runCatching keep their control flow when the inner loading call is fixed. */
    @Test
    fun classForNameOrNullPreservesExplicitReturns() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(name: String, loader: ClassLoader): Class<*>? {
                        (runCatching { return Class.forName(name, false, loader) }).getOrNull()
                        return null
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 4: Replace with 'toClass':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.toClass
                @@ -4 +5 @@
                -    (runCatching { return Class.forName(name, false, loader) }).getOrNull()
                +    (runCatching { return name.toClass(initialize = false, loader = loader) }).getOrNull()
                """.trimIndent()
            )
    }

    /** Receiver runCatching overloads retain receiver evaluation when offering direct loading fixes. */
    @Test
    fun classForNameReceiverRunCatchingKeepsItsReceiver() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun receiver(): Any = error("receiver")
                    fun inspect(name: String, loader: ClassLoader) =
                        receiver().runCatching { Class.forName(name, false, loader) }.getOrNull()
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(1, Severity.INFORMATIONAL)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 5: Replace with 'toClass':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.toClass
                @@ -5 +6 @@
                -    receiver().runCatching { Class.forName(name, false, loader) }.getOrNull()
                +    receiver().runCatching { name.toClass(initialize = false, loader = loader) }.getOrNull()
                """.trimIndent()
            )
    }

    /** Casts around larger expressions retain their transformations and nullable wrappers. */
    @Test
    fun classForNameNestedCallsDoNotReplaceSurroundingExpressions() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    fun inspect(name: String) {
                        val transformed = Class.forName(name).let { String::class.java } as Class<Runnable>
                        val cast = runCatching { Class.forName(name) as Class<Runnable> }.getOrNull()
                        val safe = runCatching { Class.forName(name) as? Class<Runnable> }.getOrNull()
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(4, Severity.INFORMATIONAL)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 4: Replace with 'classOf':
                @@ -1,0 +2 @@
                +import com.highcapable.kavaref.extension.classOf
                @@ -4 +5 @@
                -    val transformed = Class.forName(name).let { String::class.java } as Class<Runnable>
                +    val transformed = Class.forName(name).let { classOf<String>() } as Class<Runnable>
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

    /** Raw type casts keep their ParameterizedType requirement for class, parameterized and generic array inputs. */
    @Test
    fun rawTypeCastsDoNotSuggestBroaderTypeConversions() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.ParameterizedType
                    import java.lang.reflect.Type

                    class Types {
                        lateinit var parameterized: List<String>
                        lateinit var genericArray: Array<List<String>>
                    }

                    fun inspect(type: Type) = (type as ParameterizedType).rawType as Class<*>
                    fun classInput(type: Class<*>) = (type as ParameterizedType).rawType as Class<*>
                    fun parameterizedInput(owner: Class<Types>) = (owner.getDeclaredField("parameterized").genericType as ParameterizedType).rawType as Class<*>
                    fun genericArrayInput(owner: Class<Types>) = (owner.getDeclaredField("genericArray").genericType as ParameterizedType).rawType as Class<*>
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectClean()
    }

    /** Custom parameterized types retain the Class assertion on their raw type. */
    @Test
    fun rawTypeCastsDoNotRecursivelyConvertCustomRawTypes() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.ParameterizedType
                    import java.lang.reflect.Type

                    fun parameterized(raw: Type) = object : ParameterizedType {
                        override fun getRawType() = raw
                        override fun getActualTypeArguments() = emptyArray<Type>()
                        override fun getOwnerType(): Type? = null
                    }

                    fun inspect(raw: Type) = (parameterized(raw) as ParameterizedType).rawType as Class<*>
                    fun direct(type: ParameterizedType) = type.rawType as Class<*>
                    fun safe(type: Type) = (type as? ParameterizedType)?.rawType as? Class<*>
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectClean()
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

    /** Raw bridge and varargs bit checks are not replaced for methods, constructors or general members. */
    @Test
    fun modifierBitChecksSkipNonFieldMembers() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Constructor
                    import java.lang.reflect.Member
                    import java.lang.reflect.Method
                    import java.lang.reflect.Modifier

                    fun inspect(method: Method, constructor: Constructor<*>, member: Member) {
                        Modifier.isVolatile(method.modifiers)
                        Modifier.isTransient(method.modifiers)
                        Modifier.isVolatile(constructor.modifiers)
                        Modifier.isTransient(constructor.modifiers)
                        Modifier.isVolatile(member.modifiers)
                        Modifier.isTransient(member.modifiers)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectClean()
    }

    /** Field modifier checks retain equivalent extension suggestions and working fixes. */
    @Test
    fun fieldModifierChecksHaveEquivalentFixes() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Field
                    import java.lang.reflect.Modifier

                    fun inspect(field: Field) {
                        val volatile = Modifier.isVolatile(field.modifiers)
                        val transient = Modifier.isTransient(field.modifiers)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expect(
                """
                src/test/pkg/test.kt:7: Hint: Can be replaced with field.isVolatile [ReplaceWithKavaRefExtension]
                    val volatile = Modifier.isVolatile(field.modifiers)
                                   ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/test.kt:8: Hint: Can be replaced with field.isTransient [ReplaceWithKavaRefExtension]
                    val transient = Modifier.isTransient(field.modifiers)
                                    ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                0 errors, 0 warnings, 2 hints
                """.trimIndent()
            )
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 7: Replace with 'isVolatile':
                @@ -2,0 +3 @@
                +import com.highcapable.kavaref.extension.isVolatile
                @@ -7 +8 @@
                -    val volatile = Modifier.isVolatile(field.modifiers)
                +    val volatile = field.isVolatile
                Fix for src/test/pkg/test.kt line 8: Replace with 'isTransient':
                @@ -2,0 +3 @@
                +import com.highcapable.kavaref.extension.isTransient
                @@ -8 +9 @@
                -    val transient = Modifier.isTransient(field.modifiers)
                +    val transient = field.isTransient
                """.trimIndent()
            )
    }

    /** Class modifier suggestions are limited to supported extension properties. */
    @Test
    fun classModifierChecksSkipUnsupportedProperties() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Modifier

                    fun inspect(clazz: Class<*>) {
                        Modifier.isSynchronized(clazz.modifiers)
                        Modifier.isVolatile(clazz.modifiers)
                        Modifier.isTransient(clazz.modifiers)
                        Modifier.isNative(clazz.modifiers)
                        Modifier.isStrict(clazz.modifiers)
                        Modifier.isInterface(clazz.modifiers)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectClean()
    }

    /** Member modifier suggestions require a static receiver that supports the property. */
    @Test
    fun memberModifierChecksSkipUnsupportedProperties() {
        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import java.lang.reflect.Constructor
                    import java.lang.reflect.Executable
                    import java.lang.reflect.Field
                    import java.lang.reflect.Member
                    import java.lang.reflect.Method
                    import java.lang.reflect.Modifier

                    fun inspect(member: Member, executable: Executable, field: Field, method: Method, constructor: Constructor<*>) {
                        Modifier.isStatic(member.modifiers)
                        Modifier.isFinal(member.modifiers)
                        Modifier.isSynchronized(member.modifiers)
                        Modifier.isVolatile(member.modifiers)
                        Modifier.isTransient(member.modifiers)
                        Modifier.isNative(member.modifiers)
                        Modifier.isInterface(member.modifiers)
                        Modifier.isAbstract(member.modifiers)
                        Modifier.isStrict(member.modifiers)
                        Modifier.isStatic(executable.modifiers)
                        Modifier.isFinal(executable.modifiers)
                        Modifier.isSynchronized(executable.modifiers)
                        Modifier.isVolatile(executable.modifiers)
                        Modifier.isTransient(executable.modifiers)
                        Modifier.isNative(executable.modifiers)
                        Modifier.isInterface(executable.modifiers)
                        Modifier.isAbstract(executable.modifiers)
                        Modifier.isStrict(executable.modifiers)
                        Modifier.isSynchronized(field.modifiers)
                        Modifier.isNative(field.modifiers)
                        Modifier.isInterface(field.modifiers)
                        Modifier.isAbstract(field.modifiers)
                        Modifier.isStrict(field.modifiers)
                        Modifier.isInterface(method.modifiers)
                        Modifier.isStrict(method.modifiers)
                        Modifier.isStatic(constructor.modifiers)
                        Modifier.isFinal(constructor.modifiers)
                        Modifier.isSynchronized(constructor.modifiers)
                        Modifier.isNative(constructor.modifiers)
                        Modifier.isInterface(constructor.modifiers)
                        Modifier.isAbstract(constructor.modifiers)
                        Modifier.isStrict(constructor.modifiers)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectClean()
    }

    /** Supported modifier checks produce fixes using the available receiver-specific overloads. */
    @Test
    fun supportedModifierChecksHaveApplicableFixes() {
        val fixedSources = mutableListOf<String>()

        lint()
            .allowMissingSdk()
            .files(
                EXTENSION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.extension.isAbstract
                    import com.highcapable.kavaref.extension.isFinal
                    import com.highcapable.kavaref.extension.isNative
                    import com.highcapable.kavaref.extension.isPrivate
                    import com.highcapable.kavaref.extension.isProtected
                    import com.highcapable.kavaref.extension.isPublic
                    import com.highcapable.kavaref.extension.isStatic
                    import com.highcapable.kavaref.extension.isSynchronized
                    import com.highcapable.kavaref.extension.isTransient
                    import com.highcapable.kavaref.extension.isVolatile
                    import java.lang.reflect.Constructor
                    import java.lang.reflect.Executable
                    import java.lang.reflect.Field
                    import java.lang.reflect.Member
                    import java.lang.reflect.Method
                    import java.lang.reflect.Modifier

                    fun inspect(clazz: Class<*>, member: Member, executable: Executable, field: Field, method: Method, constructor: Constructor<*>) {
                        Modifier.isPublic(clazz.modifiers)
                        Modifier.isPrivate(clazz.modifiers)
                        Modifier.isProtected(clazz.modifiers)
                        Modifier.isStatic(clazz.modifiers)
                        Modifier.isFinal(clazz.modifiers)
                        Modifier.isAbstract(clazz.modifiers)
                        Modifier.isPublic(member.modifiers)
                        Modifier.isPrivate(member.modifiers)
                        Modifier.isProtected(member.modifiers)
                        Modifier.isPublic(executable.modifiers)
                        Modifier.isPrivate(executable.modifiers)
                        Modifier.isProtected(executable.modifiers)
                        Modifier.isPublic(field.modifiers)
                        Modifier.isPrivate(field.modifiers)
                        Modifier.isProtected(field.modifiers)
                        Modifier.isStatic(field.modifiers)
                        Modifier.isFinal(field.modifiers)
                        Modifier.isVolatile(field.modifiers)
                        Modifier.isTransient(field.modifiers)
                        Modifier.isPublic(method.modifiers)
                        Modifier.isPrivate(method.modifiers)
                        Modifier.isProtected(method.modifiers)
                        Modifier.isStatic(method.modifiers)
                        Modifier.isFinal(method.modifiers)
                        Modifier.isSynchronized(method.modifiers)
                        Modifier.isNative(method.modifiers)
                        Modifier.isAbstract(method.modifiers)
                        Modifier.isStrict(method.modifiers)
                        Modifier.isPublic(constructor.modifiers)
                        Modifier.isPrivate(constructor.modifiers)
                        Modifier.isProtected(constructor.modifiers)
                        Modifier.isStrict(constructor.modifiers)
                    }
                    """.trimIndent()
                )
            )
            .issues(ExtensionUsageDetector.ISSUE)
            .run()
            .expectCount(30, Severity.INFORMATIONAL)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg

                import com.highcapable.kavaref.extension.isAbstract
                import com.highcapable.kavaref.extension.isFinal
                import com.highcapable.kavaref.extension.isNative
                import com.highcapable.kavaref.extension.isPrivate
                import com.highcapable.kavaref.extension.isProtected
                import com.highcapable.kavaref.extension.isPublic
                import com.highcapable.kavaref.extension.isStatic
                import com.highcapable.kavaref.extension.isSynchronized
                import com.highcapable.kavaref.extension.isTransient
                import com.highcapable.kavaref.extension.isVolatile
                import java.lang.reflect.Constructor
                import java.lang.reflect.Executable
                import java.lang.reflect.Field
                import java.lang.reflect.Member
                import java.lang.reflect.Method
                import java.lang.reflect.Modifier

                fun inspect(clazz: Class<*>, member: Member, executable: Executable, field: Field, method: Method, constructor: Constructor<*>) {
                    clazz.isPublic
                    clazz.isPrivate
                    clazz.isProtected
                    clazz.isStatic
                    clazz.isFinal
                    clazz.isAbstract
                    member.isPublic
                    member.isPrivate
                    member.isProtected
                    executable.isPublic
                    executable.isPrivate
                    executable.isProtected
                    field.isPublic
                    field.isPrivate
                    field.isProtected
                    field.isStatic
                    field.isFinal
                    field.isVolatile
                    field.isTransient
                    method.isPublic
                    method.isPrivate
                    method.isProtected
                    method.isStatic
                    method.isFinal
                    method.isSynchronized
                    method.isNative
                    method.isAbstract
                    Modifier.isStrict(method.modifiers)
                    constructor.isPublic
                    constructor.isPrivate
                    constructor.isProtected
                    Modifier.isStrict(constructor.modifiers)
                }
                """.trimIndent()
            ),
            fixedSources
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