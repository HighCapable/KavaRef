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