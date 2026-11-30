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