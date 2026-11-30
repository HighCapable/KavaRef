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
package com.highcapable.kavaref.android.lint.detector

import com.android.tools.lint.checks.infrastructure.TestFiles.java
import com.android.tools.lint.checks.infrastructure.TestFiles.kotlin
import com.android.tools.lint.checks.infrastructure.TestLintTask.lint
import org.junit.Assert
import org.junit.Test

class ExecutableConditionDetectorTest {

    private companion object {
        val CONDITION_STUBS = kotlin(
            """
            package com.highcapable.kavaref.condition.base

            open class MemberCondition {
                open fun name(name: String) = this
                open fun modifiers(vararg modifiers: Any) = this
                open fun modifiersNot(vararg modifiers: Any) = this
                open fun annotations(vararg annotations: Any) = this
                open fun annotationsNot(vararg annotations: Any) = this
                open fun emptyAnnotations() = this
                open fun emptyAnnotationsNot() = this
            }

            open class ExecutableCondition : MemberCondition() {
                val annotatedReturnType = mutableSetOf<Any>()
                val annotatedReturnTypeNot = mutableSetOf<Any>()
                val annotatedReceiverType = mutableSetOf<Any>()
                val annotatedReceiverTypeNot = mutableSetOf<Any>()
                val annotatedParameterTypes = mutableListOf<Set<Any>>()
                val annotatedParameterTypesNot = mutableListOf<Set<Any>>()
                val annotatedExceptionTypes = mutableListOf<Set<Any>>()
                val annotatedExceptionTypesNot = mutableListOf<Set<Any>>()

                open fun parameters(vararg types: Any) = this
                open fun parametersNot(vararg types: Any) = this
                open fun emptyParameters() = this
                open fun emptyParametersNot() = this
                open fun typeParameters(vararg types: Any) = this
                open fun typeParametersNot(vararg types: Any) = this
                open fun emptyTypeParameters() = this
                open fun emptyTypeParametersNot() = this
                open fun exceptionTypes(vararg types: Any) = this
                open fun exceptionTypesNot(vararg types: Any) = this
                open fun emptyExceptionTypes() = this
                open fun emptyExceptionTypesNot() = this
                open fun genericExceptionTypes(vararg types: Any) = this
                open fun genericExceptionTypesNot(vararg types: Any) = this
                open fun emptyGenericExceptionTypes() = this
                open fun emptyGenericExceptionTypesNot() = this
                open fun genericParameters(vararg types: Any) = this
                open fun genericParametersNot(vararg types: Any) = this
                open fun parameterAnnotations(vararg annotations: Set<Any>) = this
                open fun parameterAnnotationsNot(vararg annotations: Set<Any>) = this
                open fun annotatedReturnType(vararg types: Any) = this
                open fun annotatedReturnTypeNot(vararg types: Any) = this
                open fun annotatedReceiverType(vararg types: Any) = this
                open fun annotatedReceiverTypeNot(vararg types: Any) = this
                open fun annotatedParameterTypes(vararg types: Set<Any>) = this
                open fun annotatedParameterTypesNot(vararg types: Set<Any>) = this
                open fun annotatedExceptionTypes(vararg types: Set<Any>) = this
                open fun annotatedExceptionTypesNot(vararg types: Set<Any>) = this
            }
            """.trimIndent()
        )
        val METHOD_CONDITION_STUB = kotlin(
            """
            package com.highcapable.kavaref.condition

            import com.highcapable.kavaref.condition.base.ExecutableCondition

            class MethodCondition : ExecutableCondition() {
                override fun name(name: String) = this
                override fun modifiers(vararg modifiers: Any) = this
                override fun annotations(vararg annotations: Any) = this
                override fun parameters(vararg types: Any) = this
                override fun emptyParameters() = this
                override fun exceptionTypes(vararg types: Any) = this
                override fun emptyExceptionTypes() = this
                override fun genericParameters(vararg types: Any) = this
                override fun parameterAnnotations(vararg annotations: Set<Any>) = this
                override fun annotatedReturnType(vararg types: Any) = this
                override fun annotatedParameterTypes(vararg types: Set<Any>) = this
                override fun annotatedExceptionTypes(vararg types: Set<Any>) = this
            }
            """.trimIndent()
        )
        val CONSTRUCTOR_CONDITION_STUB = kotlin(
            """
            package com.highcapable.kavaref.condition

            import com.highcapable.kavaref.condition.base.ExecutableCondition

            class ConstructorCondition : ExecutableCondition() {
                override fun parametersNot(vararg types: Any) = this
                override fun modifiersNot(vararg modifiers: Any) = this
                override fun annotatedReceiverTypeNot(vararg types: Any) = this
            }
            """.trimIndent()
        )
        val FIELD_CONDITION_STUB = kotlin(
            """
            package com.highcapable.kavaref.condition

            import com.highcapable.kavaref.condition.base.MemberCondition

            class FieldCondition : MemberCondition() {
                override fun annotationsNot(vararg annotations: Any) = this
                override fun modifiersNot(vararg modifiers: Any) = this
            }
            """.trimIndent()
        )
    }

    /** Empty condition calls suggest and apply their matching empty-condition functions. */
    @Test
    fun emptyArgumentsWithExactCounterpartSuggestsEmptyFunction() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                METHOD_CONDITION_STUB,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.MethodCondition

                    fun configure(condition: MethodCondition) {
                        condition.parameters()
                        condition.exceptionTypes()
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expect(
                """
                src/test/pkg/test.kt:6: Warning: No arguments are found, did you mean emptyParameters()? [EmptyConditionArguments]
                    condition.parameters()
                              ~~~~~~~~~~~~
                src/test/pkg/test.kt:7: Warning: No arguments are found, did you mean emptyExceptionTypes()? [EmptyConditionArguments]
                    condition.exceptionTypes()
                              ~~~~~~~~~~~~~~~~
                0 errors, 2 warnings
                """.trimIndent()
            )
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 6: Replace with emptyParameters():
                @@ -6 +6 @@
                -    condition.parameters()
                +    condition.emptyParameters()
                Fix for src/test/pkg/test.kt line 7: Replace with emptyExceptionTypes():
                @@ -7 +7 @@
                -    condition.exceptionTypes()
                +    condition.emptyExceptionTypes()
                """.trimIndent()
            )
    }

    /** Empty calls without an empty-condition counterpart are reported and deleted. */
    @Test
    fun emptyArgumentsWithoutCounterpartDeletesNoOpCallInsteadOfWrongEmptyParameters() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                METHOD_CONDITION_STUB,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.MethodCondition

                    fun configure(condition: MethodCondition) {
                        condition.parameterAnnotations()
                        condition.genericParameters()
                        condition.modifiers()
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expect(
                """
                src/test/pkg/test.kt:6: Warning: parameterAnnotations() without arguments adds no condition [EmptyConditionArguments]
                    condition.parameterAnnotations()
                    ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/test.kt:7: Warning: genericParameters() without arguments adds no condition [EmptyConditionArguments]
                    condition.genericParameters()
                    ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/test.kt:8: Warning: modifiers() without arguments adds no condition [EmptyConditionArguments]
                    condition.modifiers()
                    ~~~~~~~~~~~~~~~~~~~~~
                0 errors, 3 warnings
                """.trimIndent()
            )
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 6: Delete Call Expression:
                @@ -6 +5,0 @@
                -    condition.parameterAnnotations()
                Fix for src/test/pkg/test.kt line 7: Delete Call Expression:
                @@ -7 +6,0 @@
                -    condition.genericParameters()
                Fix for src/test/pkg/test.kt line 8: Delete Call Expression:
                @@ -8 +7,0 @@
                -    condition.modifiers()
                """.trimIndent()
            )
    }

    /** Unsupported annotation conditions produce only the platform error when arguments are empty. */
    @Test
    fun unsupportedAnnotatedConditionWithZeroArgumentsDoesNotDoubleReport() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                METHOD_CONDITION_STUB,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.MethodCondition

                    fun configure(condition: MethodCondition) {
                        condition.annotatedParameterTypes()
                        condition.annotatedExceptionTypes()
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expect(
                """
                src/test/pkg/test.kt:6: Error: annotatedParameterTypes is not supported on Android [UnsupportedExecutableCondition]
                    condition.annotatedParameterTypes()
                    ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                src/test/pkg/test.kt:7: Error: annotatedExceptionTypes is not supported on Android [UnsupportedExecutableCondition]
                    condition.annotatedExceptionTypes()
                    ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                2 errors, 0 warnings
                """.trimIndent()
            )
    }

    /** Every empty-condition counterpart replaces only the call in Kotlin and Java fluent expressions. */
    @Test
    fun emptyCounterpartsPreserveFluentExpressions() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun configure(condition: ExecutableCondition) = condition
                        .parameters().parametersNot()
                        .typeParameters().typeParametersNot()
                        .exceptionTypes().exceptionTypesNot()
                        .genericExceptionTypes().genericExceptionTypesNot()
                        .annotations().annotationsNot()
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;

                    public class JavaCaller {
                        public ExecutableCondition configure(ExecutableCondition condition) {
                            return condition.parameters().parametersNot()
                                .typeParameters().typeParametersNot()
                                .exceptionTypes().exceptionTypesNot()
                                .genericExceptionTypes().genericExceptionTypesNot()
                                .annotations().annotationsNot();
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE)
            .run()
            .expectWarningCount(20)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg;

                import com.highcapable.kavaref.condition.base.ExecutableCondition;

                public class JavaCaller {
                    public ExecutableCondition configure(ExecutableCondition condition) {
                        return condition.emptyParameters().emptyParametersNot()
                            .emptyTypeParameters().emptyTypeParametersNot()
                            .emptyExceptionTypes().emptyExceptionTypesNot()
                            .emptyGenericExceptionTypes().emptyGenericExceptionTypesNot()
                            .emptyAnnotations().emptyAnnotationsNot();
                    }
                }
                """.trimIndent(),
                """
                package test.pkg

                import com.highcapable.kavaref.condition.base.ExecutableCondition

                fun configure(condition: ExecutableCondition) = condition
                    .emptyParameters().emptyParametersNot()
                    .emptyTypeParameters().emptyTypeParametersNot()
                    .emptyExceptionTypes().emptyExceptionTypesNot()
                    .emptyGenericExceptionTypes().emptyGenericExceptionTypesNot()
                    .emptyAnnotations().emptyAnnotationsNot()
                """.trimIndent()
            ).sorted(),
            fixedSources.sorted()
        )
    }

    /** Empty conditions are recognized when declared by constructor, field and member conditions. */
    @Test
    fun emptyConditionsCoverOtherDeclaringClasses() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                CONSTRUCTOR_CONDITION_STUB,
                FIELD_CONDITION_STUB,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.ConstructorCondition
                    import com.highcapable.kavaref.condition.FieldCondition
                    import com.highcapable.kavaref.condition.base.MemberCondition

                    fun configure(constructor: ConstructorCondition, field: FieldCondition, member: MemberCondition) {
                        constructor.parametersNot()
                        constructor.modifiersNot()
                        field.annotationsNot()
                        field.modifiersNot()
                        member.annotations()
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE)
            .run()
            .expectWarningCount(5)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 8: Replace with emptyParametersNot():
                @@ -8 +8 @@
                -    constructor.parametersNot()
                +    constructor.emptyParametersNot()
                Fix for src/test/pkg/test.kt line 9: Delete Call Expression:
                @@ -9 +8,0 @@
                -    constructor.modifiersNot()
                Fix for src/test/pkg/test.kt line 10: Replace with emptyAnnotationsNot():
                @@ -10 +10 @@
                -    field.annotationsNot()
                +    field.emptyAnnotationsNot()
                Fix for src/test/pkg/test.kt line 11: Delete Call Expression:
                @@ -11 +10,0 @@
                -    field.modifiersNot()
                Fix for src/test/pkg/test.kt line 12: Replace with emptyAnnotations():
                @@ -12 +12 @@
                -    member.annotations()
                +    member.emptyAnnotations()
                """.trimIndent()
            )
    }

    /** Every no-op name is removed from Kotlin and Java chains without deleting the receiver or following calls. */
    @Test
    fun noOpFixesPreserveFluentChains() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun configure(condition: ExecutableCondition) = condition
                        .genericParameters().genericParametersNot()
                        .parameterAnnotations().parameterAnnotationsNot()
                        .modifiers().modifiersNot()
                        .name("target")
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;

                    public class JavaCaller {
                        public ExecutableCondition configure(ExecutableCondition condition) {
                            return condition.genericParameters().genericParametersNot()
                                .parameterAnnotations().parameterAnnotationsNot()
                        .modifiers().modifiersNot().name("target");
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE)
            .run()
            .expectWarningCount(12)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg;

                import com.highcapable.kavaref.condition.base.ExecutableCondition;

                public class JavaCaller {
                    public ExecutableCondition configure(ExecutableCondition condition) {
                        return condition.name("target");
                    }
                }
                """.trimIndent(),
                """
                package test.pkg

                import com.highcapable.kavaref.condition.base.ExecutableCondition

                fun configure(condition: ExecutableCondition) = condition
                    .name("target")
                """.trimIndent()
            ).sorted(),
            fixedSources.sorted()
        )
    }

    /** Unsupported function names are reported for both languages even when arguments are supplied. */
    @Test
    fun unsupportedFunctionsCoverAllNamesInKotlinAndJava() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                METHOD_CONDITION_STUB,
                CONSTRUCTOR_CONDITION_STUB,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.MethodCondition
                    import com.highcapable.kavaref.condition.ConstructorCondition

                    fun configure(condition: MethodCondition, constructor: ConstructorCondition) {
                        condition.annotatedReturnType(String::class.java)
                        condition.annotatedReturnTypeNot(String::class.java)
                        condition.annotatedReceiverType(String::class.java)
                        constructor.annotatedReceiverTypeNot(String::class.java)
                        condition.annotatedParameterTypes(setOf(String::class.java))
                        condition.annotatedParameterTypesNot(setOf(String::class.java))
                        condition.annotatedExceptionTypes(setOf(String::class.java))
                        condition.annotatedExceptionTypesNot(setOf(String::class.java))
                    }
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.MethodCondition;
                    import java.util.Collections;

                    public class JavaCaller {
                        public void configure(MethodCondition condition) {
                            condition.annotatedReturnType(String.class);
                            condition.annotatedReturnTypeNot(String.class);
                            condition.annotatedReceiverType(String.class);
                            condition.annotatedReceiverTypeNot(String.class);
                            condition.annotatedParameterTypes(Collections.singleton(String.class));
                            condition.annotatedParameterTypesNot(Collections.singleton(String.class));
                            condition.annotatedExceptionTypes(Collections.singleton(String.class));
                            condition.annotatedExceptionTypesNot(Collections.singleton(String.class));
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expectErrorCount(16)
            .expectWarningCount(0)
    }

    /** Kotlin unsupported properties and Java getters are all diagnosed, with fixes for unused statements. */
    @Test
    fun unsupportedPropertiesAndGettersCoverAllNames() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun configure(condition: ExecutableCondition) {
                        condition.annotatedReturnType
                        condition.annotatedReturnTypeNot
                        condition.annotatedReceiverType
                        condition.annotatedReceiverTypeNot
                        condition.annotatedParameterTypes
                        condition.annotatedParameterTypesNot
                        condition.annotatedExceptionTypes
                        condition.annotatedExceptionTypesNot
                    }
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;

                    public class JavaCaller {
                        public void configure(ExecutableCondition condition) {
                            condition.getAnnotatedReturnType();
                            condition.getAnnotatedReturnTypeNot();
                            condition.getAnnotatedReceiverType();
                            condition.getAnnotatedReceiverTypeNot();
                            condition.getAnnotatedParameterTypes();
                            condition.getAnnotatedParameterTypesNot();
                            condition.getAnnotatedExceptionTypes();
                            condition.getAnnotatedExceptionTypesNot();
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE)
            .run()
            .expectErrorCount(16)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg;

                import com.highcapable.kavaref.condition.base.ExecutableCondition;

                public class JavaCaller {
                    public void configure(ExecutableCondition condition) {
                    }
                }
                """.trimIndent(),
                """
                package test.pkg

                import com.highcapable.kavaref.condition.base.ExecutableCondition

                fun configure(condition: ExecutableCondition) {
                }
                """.trimIndent()
            ).sorted(),
            fixedSources.sorted()
        )
    }

    /** Populated conditions, explicit empty conditions and unrelated symbols produce no reports. */
    @Test
    fun supportedAndUnrelatedConditionsAreIgnored() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    class OtherCondition {
                        val annotatedReturnType = mutableSetOf<Any>()
                        fun annotatedReturnType(vararg types: Any) = this
                        fun getAnnotatedReturnType(value: String) = value
                        fun parameters(vararg types: Any) = this
                        fun modifiers(vararg values: Any) = this
                    }

                    fun configure(condition: ExecutableCondition, other: OtherCondition, types: Array<Any>) {
                        condition.annotations(String::class.java).annotationsNot(String::class.java)
                        condition.parameters(String::class.java).parametersNot(String::class.java)
                        condition.typeParameters(String::class.java).typeParametersNot(String::class.java)
                        condition.exceptionTypes(String::class.java).exceptionTypesNot(String::class.java)
                        condition.genericExceptionTypes(String::class.java).genericExceptionTypesNot(String::class.java)
                        condition.modifiers(1).modifiersNot(2)
                        condition.genericParameters(String::class.java).genericParametersNot(String::class.java)
                        condition.parameterAnnotations(emptySet()).parameterAnnotationsNot(emptySet())
                        condition.parameters(*types)
                        condition.emptyAnnotations().emptyAnnotationsNot()
                        condition.emptyParameters().emptyParametersNot()
                        condition.emptyTypeParameters().emptyTypeParametersNot()
                        condition.emptyExceptionTypes().emptyExceptionTypesNot()
                        condition.emptyGenericExceptionTypes().emptyGenericExceptionTypesNot()
                        other.annotatedReturnType().parameters().modifiers()
                        other.annotatedReturnType.add(String::class.java)
                        other.getAnnotatedReturnType("value")
                    }
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;
                    import java.util.Collections;

                    public class JavaCaller {
                        public void configure(ExecutableCondition condition, OtherCondition other, Object[] types) {
                            condition.annotations(String.class).annotationsNot(String.class);
                            condition.parameters(String.class).parametersNot(String.class);
                            condition.typeParameters(String.class).typeParametersNot(String.class);
                            condition.exceptionTypes(String.class).exceptionTypesNot(String.class);
                            condition.genericExceptionTypes(String.class).genericExceptionTypesNot(String.class);
                            condition.modifiers(1).modifiersNot(2);
                            condition.genericParameters(String.class).genericParametersNot(String.class);
                            condition.parameterAnnotations(Collections.emptySet());
                            condition.parameterAnnotationsNot(Collections.emptySet());
                            condition.parameters(types);
                            condition.emptyParameters();
                            other.annotatedReturnType().parameters().modifiers();
                            other.getAnnotatedReturnType().clear();
                            other.getAnnotatedReturnType("value");
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expectClean()
    }

    /** No-op deletion retains receiver evaluation in standalone statements and value expressions. */
    @Test
    fun noOpFixesPreserveReceiverEvaluation() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun nextCondition(): ExecutableCondition = error("effect")
                    fun configure(condition: ExecutableCondition) {
                        nextCondition().modifiers()
                        val retained = nextCondition().genericParametersNot()
                        condition.modifiersNot(); condition.name("target")
                    }
                    fun result(condition: ExecutableCondition) = condition.parameterAnnotationsNot()
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;

                    public class JavaCaller {
                        public ExecutableCondition nextCondition() { throw new IllegalStateException("effect"); }
                        public ExecutableCondition configure(ExecutableCondition condition) {
                            nextCondition().modifiers();
                            ExecutableCondition retained = nextCondition().genericParametersNot();
                            condition.modifiersNot(); condition.name("target");
                            return condition.parameterAnnotationsNot();
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE)
            .run()
            .expectWarningCount(8)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg;

                import com.highcapable.kavaref.condition.base.ExecutableCondition;

                public class JavaCaller {
                    public ExecutableCondition nextCondition() { throw new IllegalStateException("effect"); }
                    public ExecutableCondition configure(ExecutableCondition condition) {
                        nextCondition();
                        ExecutableCondition retained = nextCondition();
                         condition.name("target");
                        return condition;
                    }
                }
                """.trimIndent(),
                """
                package test.pkg

                import com.highcapable.kavaref.condition.base.ExecutableCondition

                fun nextCondition(): ExecutableCondition = error("effect")
                fun configure(condition: ExecutableCondition) {
                    nextCondition()
                    val retained = nextCondition()
                     condition.name("target")
                }
                fun result(condition: ExecutableCondition) = condition
                """.trimIndent()
            ).sorted(),
            fixedSources.sorted()
        )
    }

    /** Unsupported fluent calls retain the surrounding chain, returned value and receiver evaluation. */
    @Test
    fun unsupportedCallFixesPreserveSurroundingExpressions() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun nextCondition(): ExecutableCondition = error("effect")
                    fun configure(condition: ExecutableCondition) {
                        nextCondition().annotatedReturnType()
                        condition
                            .annotatedParameterTypes()
                            .name("target")
                    }
                    fun result(condition: ExecutableCondition) = condition.annotatedReturnTypeNot()
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;

                    public class JavaCaller {
                        public ExecutableCondition nextCondition() { throw new IllegalStateException("effect"); }
                        public ExecutableCondition configure(ExecutableCondition condition) {
                            nextCondition().annotatedReturnType();
                            condition.annotatedParameterTypes().name("target");
                            return condition.annotatedReturnTypeNot();
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE)
            .run()
            .expectErrorCount(6)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg;

                import com.highcapable.kavaref.condition.base.ExecutableCondition;

                public class JavaCaller {
                    public ExecutableCondition nextCondition() { throw new IllegalStateException("effect"); }
                    public ExecutableCondition configure(ExecutableCondition condition) {
                        nextCondition();
                        condition.name("target");
                        return condition;
                    }
                }
                """.trimIndent(),
                """
                package test.pkg

                import com.highcapable.kavaref.condition.base.ExecutableCondition

                fun nextCondition(): ExecutableCondition = error("effect")
                fun configure(condition: ExecutableCondition) {
                    nextCondition()
                    condition
                        .name("target")
                }
                fun result(condition: ExecutableCondition) = condition
                """.trimIndent()
            ).sorted(),
            fixedSources.sorted()
        )
    }

    /** Implicit calls can be deleted in Unit lambdas but not when their result is required. */
    @Test
    fun implicitReceiverFixesRespectLambdaResults() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun configure(block: ExecutableCondition.() -> Unit) = Unit
                    fun result(block: ExecutableCondition.() -> ExecutableCondition) = Unit
                    fun test() {
                        configure {
                            modifiersNot()
                        }
                        configure {
                            annotatedReturnType()
                        }
                        result {
                            genericParametersNot()
                        }
                        result {
                            annotatedReturnTypeNot()
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expectErrorCount(2)
            .expectWarningCount(2)
            .expectFixDiffs(
                """
                Fix for src/test/pkg/test.kt line 12: Delete Call Expression:
                @@ -12 +11,0 @@
                -        annotatedReturnType()
                Fix for src/test/pkg/test.kt line 9: Delete Call Expression:
                @@ -9 +8,0 @@
                -        modifiersNot()
                """.trimIndent()
            )
    }

    /** Unsupported property and getter values have no deletion fix when used by another expression. */
    @Test
    fun unsupportedPropertyValuesHaveNoFix() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun result(condition: ExecutableCondition) = condition.annotatedReturnType
                    fun configure(condition: ExecutableCondition) {
                        val size = (condition.annotatedParameterTypes).size
                        val present = condition.annotatedReceiverType.isNotEmpty()
                    }
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;
                    import java.util.Set;

                    public class JavaCaller {
                        public Set<Object> result(ExecutableCondition condition) {
                            return condition.getAnnotatedReturnType();
                        }
                        public void configure(ExecutableCondition condition) {
                            int size = (condition.getAnnotatedParameterTypes()).size();
                            boolean present = condition.getAnnotatedReceiverType().isEmpty();
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE)
            .run()
            .expectErrorCount(6)
            .expectFixDiffs("")
    }

    /** Property mutations and implicit fluent calls delete only unused unsupported conditions. */
    @Test
    fun propertyMutationAndImplicitChainFixes() {
        val fixedSources = mutableListOf<String>()
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    fun configure(condition: ExecutableCondition) {
                        condition.annotatedReturnType += String::class.java
                        (condition.annotatedReceiverType).clear()
                        condition.apply {
                            annotatedParameterTypes().parameters(String::class.java)
                            genericParametersNot().name("target")
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expectErrorCount(3)
            .expectWarningCount(1)
            .applyFixes({ _, fixes -> fixes.single() }) { _, _, contents ->
                fixedSources += contents!!.toString(Charsets.UTF_8).trimIndent()
            }

        Assert.assertEquals(
            listOf(
                """
                package test.pkg

                import com.highcapable.kavaref.condition.base.ExecutableCondition

                fun configure(condition: ExecutableCondition) {
                    condition.apply {
                        parameters(String::class.java)
                        name("target")
                    }
                }
                """.trimIndent()
            ),
            fixedSources
        )
    }

    /** Fixes must not discard receiver getters or argument evaluation. */
    @Test
    fun sideEffectingDeletionsHaveNoFix() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                kotlin(
                    """
                    package test.pkg

                    import com.highcapable.kavaref.condition.base.ExecutableCondition

                    class Holder {
                        val condition: ExecutableCondition get() = error("effect")
                    }
                    fun nextCondition(): ExecutableCondition = error("effect")
                    fun nextType(): Any = error("effect")
                    fun configure(condition: ExecutableCondition, holder: Holder) {
                        condition.annotatedReturnType(nextType())
                        nextCondition().annotatedReturnType.add(nextType())
                        holder.condition.modifiers()
                    }
                    """.trimIndent()
                ),
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.base.ExecutableCondition;

                    public class JavaCaller {
                        public ExecutableCondition nextCondition() { throw new IllegalStateException("effect"); }
                        public Object nextType() { throw new IllegalStateException("effect"); }
                        public void configure(ExecutableCondition condition) {
                            condition.annotatedReturnType(nextType());
                            nextCondition().getAnnotatedReturnType().add(nextType());
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expectErrorCount(4)
            .expectWarningCount(1)
            .expectFixDiffs("")
    }

    /** Unsupported Java condition getter calls are reported and removed by the fix. */
    @Test
    fun javaUnsupportedGetterCallIsReportedAndFixed() {
        lint()
            .allowMissingSdk()
            .files(
                CONDITION_STUBS,
                METHOD_CONDITION_STUB,
                java(
                    """
                    package test.pkg;

                    import com.highcapable.kavaref.condition.MethodCondition;

                    public class JavaCaller {
                        public void configure(MethodCondition condition) {
                            condition.getAnnotatedReturnType().add(Deprecated.class);
                            condition.name("target");
                        }
                    }
                    """.trimIndent()
                )
            )
            .issues(
                ExecutableConditionDetector.UNSUPPORTED_EXECUTABLE_CONDITION_ISSUE,
                ExecutableConditionDetector.EMPTY_CONDITION_ARGUMENTS_ISSUE
            )
            .run()
            .expect(
                """
                src/test/pkg/JavaCaller.java:7: Error: getAnnotatedReturnType is not supported on Android [UnsupportedExecutableCondition]
                        condition.getAnnotatedReturnType().add(Deprecated.class);
                        ~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
                1 errors, 0 warnings
                """.trimIndent()
            )
            .expectFixDiffs(
                """
                Fix for src/test/pkg/JavaCaller.java line 7: Delete Call Expression:
                @@ -7 +6,0 @@
                -        condition.getAnnotatedReturnType().add(Deprecated.class);
                """.trimIndent()
            )
    }
}