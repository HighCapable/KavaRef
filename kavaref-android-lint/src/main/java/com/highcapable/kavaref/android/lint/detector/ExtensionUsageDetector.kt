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
 * This file is created by fankes on 2026/6/6.
 */
package com.highcapable.kavaref.android.lint.detector

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.highcapable.kavaref.android.lint.DeclaredSymbol
import com.highcapable.kavaref.android.lint.detector.extension.buildReplaceFix
import com.highcapable.kavaref.android.lint.detector.extension.createKotlinOnlyUastHandler
import com.highcapable.kavaref.android.lint.detector.extension.findClassForNameCall
import com.highcapable.kavaref.android.lint.detector.extension.isMethodOf
import com.highcapable.kavaref.android.lint.detector.extension.isNullableType
import com.highcapable.kavaref.android.lint.detector.extension.isPassedAsUnitFunction
import com.highcapable.kavaref.android.lint.detector.extension.operandText
import com.highcapable.kavaref.android.lint.detector.extension.parentLogicalNot
import com.highcapable.kavaref.android.lint.detector.extension.resultOfLambda
import com.highcapable.kavaref.android.lint.detector.extension.singleExpression
import com.highcapable.kavaref.android.lint.detector.extension.unwrapParentheses
import com.highcapable.kavaref.android.lint.detector.extension.wrapForParent
import com.highcapable.kavaref.android.lint.detector.extension.wrapInfixForParent
import com.intellij.psi.PsiClass
import com.intellij.psi.PsiClassType
import com.intellij.psi.PsiField
import com.intellij.psi.PsiMethod
import com.intellij.psi.PsiVariable
import org.jetbrains.kotlin.analysis.api.analyze
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtClassLiteralExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtNullableType
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProjectionKind
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtPsiUtil
import org.jetbrains.kotlin.psi.KtTypeAlias
import org.jetbrains.kotlin.psi.KtTypeElement
import org.jetbrains.kotlin.psi.KtTypeReference
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.uast.UBinaryExpression
import org.jetbrains.uast.UBinaryExpressionWithType
import org.jetbrains.uast.UBlockExpression
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UClassLiteralExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UExpression
import org.jetbrains.uast.ULambdaExpression
import org.jetbrains.uast.ULiteralExpression
import org.jetbrains.uast.UParenthesizedExpression
import org.jetbrains.uast.UPrefixExpression
import org.jetbrains.uast.UQualifiedReferenceExpression
import org.jetbrains.uast.UResolvable
import org.jetbrains.uast.UReturnExpression
import org.jetbrains.uast.USimpleNameReferenceExpression
import org.jetbrains.uast.USuperExpression
import org.jetbrains.uast.UThisExpression
import org.jetbrains.uast.UastBinaryExpressionWithTypeKind
import org.jetbrains.uast.UastBinaryOperator
import org.jetbrains.uast.UastPrefixOperator

class ExtensionUsageDetector : Detector(), Detector.UastScanner {

    companion object {

        private const val EXTENSION_PACKAGE_NAME = "${DeclaredSymbol.KAVAREF_PACKAGE_NAME}.extension"
        private const val EXTENSION_MARKER_CLASS = "$EXTENSION_PACKAGE_NAME.TypeRef"

        private const val JAVA_CLASS = "java.lang.Class"
        private const val JAVA_REFLECT_ARRAY_CLASS = "java.lang.reflect.Array"
        private const val JAVA_REFLECT_MODIFIER_CLASS = "java.lang.reflect.Modifier"
        private const val JAVA_REFLECT_ACCESSIBLE_OBJECT_CLASS = "java.lang.reflect.AccessibleObject"
        private const val JAVA_REFLECT_MEMBER_CLASS = "java.lang.reflect.Member"
        private const val JAVA_REFLECT_FIELD_CLASS = "java.lang.reflect.Field"
        private const val JAVA_REFLECT_METHOD_CLASS = "java.lang.reflect.Method"
        private const val JAVA_REFLECT_PARAMETERIZED_TYPE_CLASS = "java.lang.reflect.ParameterizedType"
        private const val JAVA_ARRAY_NEW_INSTANCE = "newInstance"
        private const val JAVA_CLASS_FOR_NAME = "forName"
        private const val JAVA_CLASS_LITERAL = "java"
        private const val JAVA_CLASS_OBJECT_TYPE = "javaObjectType"
        private const val JAVA_CLASS_PRIMITIVE_TYPE = "javaPrimitiveType"
        private const val JAVA_CLASS_PROPERTY = "javaClass"
        private const val JAVA_CLASS_IS_ASSIGNABLE_FROM = "isAssignableFrom"
        private const val JAVA_CLASS_GET_INTERFACES = "getInterfaces"
        private const val JAVA_CLASS_GET_GENERIC_SUPERCLASS = "getGenericSuperclass"
        private const val JAVA_PARAMETERIZED_TYPE_GET_ACTUAL_TYPE_ARGUMENTS = "getActualTypeArguments"
        private const val KOTLIN_RUN_CATCHING = "runCatching"
        private const val KOTLIN_RESULT_GET_OR_NULL = "getOrNull"
        private const val JAVA_COLLECTION_IS_NOT_EMPTY = "isNotEmpty"
        private const val JAVA_COLLECTION_IS_EMPTY = "isEmpty"
        private const val JAVA_COLLECTION_SIZE = "size"
        private const val JAVA_ACCESSIBLE_PROPERTY = "isAccessible"
        private const val JAVA_MODIFIERS_PROPERTY = "modifiers"

        private val JAVA_WRAPPER_CLASSES = setOf(
            "java.lang.Boolean", "java.lang.Character", "java.lang.Byte", "java.lang.Short",
            "java.lang.Integer", "java.lang.Long", "java.lang.Float", "java.lang.Double", "java.lang.Void"
        )
        private val KOTLIN_PRIMITIVE_TYPES = setOf("Boolean", "Char", "Byte", "Short", "Int", "Long", "Float", "Double")

        private const val ARRAY_CLASS = "ArrayClass"
        private const val CLASS_OF = "classOf"
        private const val TO_CLASS = "toClass"
        private const val TO_CLASS_OR_NULL = "toClassOrNull"
        private const val IS_SUBCLASS_OF = "isSubclassOf"
        private const val IS_NOT_SUBCLASS_OF = "isNotSubclassOf"
        private const val GENERIC_SUPERCLASS_TYPE_ARGUMENTS = "genericSuperclassTypeArguments"
        private const val HAS_INTERFACES = "hasInterfaces"
        private const val MAKE_ACCESSIBLE = "makeAccessible"
        private const val PRIMITIVE_TYPE_PARAMETER = "primitiveType"

        private const val MODIFIER_IS_PUBLIC = "isPublic"
        private const val MODIFIER_IS_PRIVATE = "isPrivate"
        private const val MODIFIER_IS_PROTECTED = "isProtected"
        private const val MODIFIER_IS_STATIC = "isStatic"
        private const val MODIFIER_IS_FINAL = "isFinal"
        private const val MODIFIER_IS_SYNCHRONIZED = "isSynchronized"
        private const val MODIFIER_IS_VOLATILE = "isVolatile"
        private const val MODIFIER_IS_TRANSIENT = "isTransient"
        private const val MODIFIER_IS_NATIVE = "isNative"
        private const val MODIFIER_IS_INTERFACE = "isInterface"
        private const val MODIFIER_IS_ABSTRACT = "isAbstract"

        private const val ARRAY_CLASS_IMPORT = "$EXTENSION_PACKAGE_NAME.$ARRAY_CLASS"
        private const val CLASS_OF_IMPORT = "$EXTENSION_PACKAGE_NAME.$CLASS_OF"
        private const val TO_CLASS_IMPORT = "$EXTENSION_PACKAGE_NAME.$TO_CLASS"
        private const val TO_CLASS_OR_NULL_IMPORT = "$EXTENSION_PACKAGE_NAME.$TO_CLASS_OR_NULL"
        private const val IS_SUBCLASS_OF_IMPORT = "$EXTENSION_PACKAGE_NAME.$IS_SUBCLASS_OF"
        private const val IS_NOT_SUBCLASS_OF_IMPORT = "$EXTENSION_PACKAGE_NAME.$IS_NOT_SUBCLASS_OF"
        private const val HAS_INTERFACES_IMPORT = "$EXTENSION_PACKAGE_NAME.$HAS_INTERFACES"
        private const val MAKE_ACCESSIBLE_IMPORT = "$EXTENSION_PACKAGE_NAME.$MAKE_ACCESSIBLE"

        private val MODIFIER_PROPERTIES = setOf(
            MODIFIER_IS_PUBLIC,
            MODIFIER_IS_PRIVATE,
            MODIFIER_IS_PROTECTED,
            MODIFIER_IS_STATIC,
            MODIFIER_IS_FINAL,
            MODIFIER_IS_SYNCHRONIZED,
            MODIFIER_IS_VOLATILE,
            MODIFIER_IS_TRANSIENT,
            MODIFIER_IS_NATIVE,
            MODIFIER_IS_INTERFACE,
            MODIFIER_IS_ABSTRACT
        )

        val ISSUE = Issue.create(
            id = "ReplaceWithKavaRefExtension",
            briefDescription = "Use KavaRef's extension instead",
            explanation = """
                Common Java reflection utility patterns can be simplified by using KavaRef extension APIs from \
                `kavaref-extension` library.

                See the documentation for more details:
                - English: https://highcapable.github.io/KavaRef/en/library/kavaref-extension
                - 简体中文: https://highcapable.github.io/KavaRef/zh-cn/library/kavaref-extension

                The `JavaClass.kt`, `JavaArrayClass.kt`, and `JavaMember.kt` provide:
                - Shorter APIs for creating array classes and resolving classes by name
                - Shorter APIs for getting generic superclass type arguments
                - Safer Kotlin-friendly `Class` helpers with primitive and wrapper class handling
                - Direct subclass and interface checks for `Class`
                - Direct modifier checks for `Class` and `Member`
                - Better accessibility handling through `makeAccessible()`

                Examples:
                ```kotlin
                // Before
                Array.newInstance(type, 0).javaClass
                Class.forName(name, initialize, loader)
                Class.forName(name, initialize, loader) as Class<Some>
                runCatching { Class.forName(name, initialize, loader) }.getOrNull()
                Some::class.java
                Some::class.javaObjectType
                Some::class.java.isAssignableFrom(value.javaClass)
                !Some::class.java.isAssignableFrom(value.javaClass)
                Some::class.java.interfaces.isNotEmpty()
                !Some::class.java.interfaces.isEmpty()
                Some::class.java.interfaces.size > 0
                Some::class.java.interfaces.isEmpty()
                Modifier.isPublic(member.modifiers)
                member.isAccessible = true

                // After
                ArrayClass(type)
                name.toClass(initialize = initialize, loader = loader)
                name.toClass<Some>(initialize = initialize, loader = loader)
                name.toClassOrNull(initialize = initialize, loader = loader)
                classOf<Some>()
                classOf<Some>(primitiveType = false)
                value.javaClass isSubclassOf Some::class.java
                value.javaClass isNotSubclassOf Some::class.java
                Some::class.java.hasInterfaces
                Some::class.java.hasInterfaces
                Some::class.java.hasInterfaces
                !Some::class.java.hasInterfaces
                member.isPublic
                member.makeAccessible()
                ```
            """.trimIndent(),
            category = Category.PRODUCTIVITY,
            priority = 5,
            severity = Severity.INFORMATIONAL,
            implementation = Implementation(
                ExtensionUsageDetector::class.java,
                Scope.JAVA_FILE_SCOPE
            )
        )
    }

    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(
        UBinaryExpression::class.java,
        UBinaryExpressionWithType::class.java,
        UCallExpression::class.java,
        UPrefixExpression::class.java,
        UQualifiedReferenceExpression::class.java
    )

    override fun createUastHandler(context: JavaContext): UElementHandler? {
        if (context.uastFile?.packageName == EXTENSION_PACKAGE_NAME) return null
        if (context.evaluator.findClass(EXTENSION_MARKER_CLASS) == null) return null

        return context.createKotlinOnlyUastHandler(object : UElementHandler() {

            override fun visitCallExpression(node: UCallExpression) {
                node.reportArrayNewInstanceJavaClass(context)
                node.reportClassForName(context)
                node.reportAssignableFrom(context)
                node.reportModifier(context)
            }

            override fun visitQualifiedReferenceExpression(node: UQualifiedReferenceExpression) {
                node.reportClassOf(context)
                node.reportHasInterfaces(context)
                node.reportClassForNameOrNull(context)
                node.reportGenericSuperclassTypeArguments(context)
            }

            override fun visitBinaryExpression(node: UBinaryExpression) {
                node.reportHasInterfaces(context)
                node.reportIsAccessible(context)
            }

            override fun visitBinaryExpressionWithType(node: UBinaryExpressionWithType) {
                node.reportClassForNameAsType(context)
            }

            override fun visitPrefixExpression(node: UPrefixExpression) {
                node.reportHasInterfaces(context)
                node.reportNotAssignableFrom(context)
            }
        })
    }

    private fun UCallExpression.reportArrayNewInstanceJavaClass(context: JavaContext) {
        if (methodName != JAVA_ARRAY_NEW_INSTANCE) return
        val method = resolve() ?: return
        if (!context.evaluator.isMemberInClass(method, JAVA_REFLECT_ARRAY_CLASS)) return
        if (valueArguments.size != 2) return
        if ((valueArguments[1] as? ULiteralExpression)?.value != 0) return

        val callExpression = (uastParent as? UQualifiedReferenceExpression)?.takeIf { it.selector == this } ?: this
        val parent = callExpression.uastParent as? UQualifiedReferenceExpression ?: return
        if (parent.receiver != callExpression) return
        if ((parent.selector.sourcePsi?.text ?: parent.selector.asSourceString()) != JAVA_CLASS_PROPERTY) return

        val elementTypeText = valueArguments[0].sourcePsi?.text ?: return
        val replacement = "$ARRAY_CLASS($elementTypeText)"
        context.report(
            issue = ISSUE,
            scope = parent,
            location = context.getLocation(parent),
            message = "Can be replaced with `$replacement`",
            quickfixData = buildReplaceFix("Replace with 'ArrayClass'", replacement, ARRAY_CLASS_IMPORT)
        )
    }

    private fun UCallExpression.reportClassForName(context: JavaContext) {
        if (!isClassForName(context)) return
        if (enclosingRunCatchingGetOrNull(context) != null) return
        val cast = directCallExpression().uastParent as? UBinaryExpressionWithType
        if (cast?.operationKind == UastBinaryExpressionWithTypeKind.TypeCast.INSTANCE && cast.extractValidClassTypeArgument() != null) return
        reportClassLoading(context, this, TO_CLASS, classForNameReplacement(TO_CLASS))
    }

    private fun UBinaryExpressionWithType.reportClassForNameAsType(context: JavaContext) {
        if (operationKind != UastBinaryExpressionWithTypeKind.TypeCast.INSTANCE) return
        val call = operand.findClassForNameCall() ?: return
        if (!call.isClassForName(context)) return
        val typeText = extractValidClassTypeArgument() ?: return
        reportClassLoading(context, this, "$TO_CLASS<$typeText>", call.classForNameReplacement(TO_CLASS, typeText))
    }

    private fun UCallExpression.isClassForName(context: JavaContext) =
        methodName == JAVA_CLASS_FOR_NAME && valueArgumentCount in setOf(1, 3) &&
            resolve()?.let { context.evaluator.isMemberInClass(it, JAVA_CLASS) } == true

    private fun UCallExpression.directCallExpression(): UExpression {
        var expression: UExpression = (uastParent as? UQualifiedReferenceExpression)?.takeIf { it.selector == this } ?: this
        while (expression.uastParent is UParenthesizedExpression) expression = expression.uastParent as UParenthesizedExpression
        return expression
    }

    private fun reportClassLoading(context: JavaContext, scope: UExpression, functionName: String, replacement: String?) {
        val message = if (replacement != null) "Can be replaced with `$replacement`" else "Consider using `String.$functionName()`"
        context.report(
            issue = ISSUE,
            scope = scope,
            location = context.getLocation(scope),
            message = message,
            quickfixData = replacement?.let {
                val importName = if (functionName == TO_CLASS_OR_NULL) TO_CLASS_OR_NULL_IMPORT else TO_CLASS_IMPORT
                buildReplaceFix("Replace with '${functionName.substringBefore('<')}'", it, importName)
            }
        )
    }

    private fun UBinaryExpressionWithType.extractValidClassTypeArgument(): String? {
        val castType = type as? PsiClassType ?: return null
        if (castType.resolve()?.qualifiedName != JAVA_CLASS) return null
        val psiTypeArg = castType.parameters.singleOrNull() ?: return null
        if (psiTypeArg.canonicalText == "kotlin.Nothing") return null
        if (psiTypeArg.annotations.any { it.qualifiedName?.endsWith(".Nullable") == true }) return null

        var ktTypeElement = when (val source = typeReference?.sourcePsi) {
            is KtTypeReference -> source.typeElement
            is KtUserType -> source
            else -> null
        }
        while (ktTypeElement is KtUserType && ktTypeElement.typeArguments.isEmpty()) {
            val alias = ktTypeElement.referenceExpression?.references
                ?.firstNotNullOfOrNull { it.resolve() as? KtTypeAlias } ?: break
            if (alias.typeParameters.isNotEmpty()) return null
            ktTypeElement = alias.getTypeReference()?.typeElement
        }
        val userType = ktTypeElement as? KtUserType ?: return null
        val projection = userType.typeArguments.singleOrNull() ?: return null
        if (projection.projectionKind != KtProjectionKind.NONE) return null
        val argReference = projection.typeReference ?: return null
        if (argReference.typeElement.unwrappedAliasElement() is KtNullableType) return null
        val argText = argReference.text.trim()
        if (argText == "Nothing" || (argReference.typeElement.unwrappedAliasElement() as? KtUserType)?.referencedName == "Nothing")
            return null

        return argText
    }

    private fun KtTypeElement?.unwrappedAliasElement(): KtTypeElement? {
        var current = this
        while (current is KtUserType && current.typeArguments.isEmpty()) {
            val alias = current.referenceExpression?.references
                ?.firstNotNullOfOrNull { it.resolve() as? KtTypeAlias } ?: break
            current = alias.getTypeReference()?.typeElement
        }
        return current
    }

    private fun UCallExpression.classForNameReplacement(functionName: String, typeText: String? = null): String? {
        if (valueArgumentCount != 3) return null
        if (!valueArguments[0].isDefinitelyNonNull() || !valueArguments[2].isDefinitelyNonNull()) return null
        if (functionName == TO_CLASS_OR_NULL && valueArguments.any { !it.isStableClassLoadingArgument() || !it.isDefinitelyNonNull() }) return null
        val className = valueArguments[0].operandText()
        val initialize = valueArguments[1].sourcePsi?.text ?: return null
        val loader = valueArguments[2].sourcePsi?.text ?: return null
        val typeParameter = typeText?.let { "<$it>" }.orEmpty()

        // Named arguments keep Class.forName's name, initialize, loader evaluation order.
        return "$className.$functionName$typeParameter(initialize = $initialize, loader = $loader)"
    }

    private fun UExpression.isDefinitelyNonNull(): Boolean {
        val expression = sourcePsi as? KtExpression ?: return false
        return analyze(expression) { expression.isDefinitelyNotNull }
    }

    private fun UExpression.isStableClassLoadingArgument(): Boolean {
        val expression = unwrapParentheses()
        if (expression is ULiteralExpression) return true
        val reference = expression.sourcePsi as? KtNameReferenceExpression ?: return false
        return when (val declaration = reference.references.firstNotNullOfOrNull { it.resolve() }) {
            is KtParameter -> !declaration.hasValOrVar()
            is KtProperty -> declaration.isLocal && !declaration.isVar && !declaration.hasDelegate() && declaration.getter == null
            else -> false
        }
    }

    private fun UQualifiedReferenceExpression.reportClassOf(context: JavaContext) {
        val selectorName = selector.sourcePsi?.text ?: selector.asSourceString()
        if (selectorName !in setOf(JAVA_CLASS_LITERAL, JAVA_CLASS_OBJECT_TYPE, JAVA_CLASS_PRIMITIVE_TYPE)) return

        val classLiteral = receiver as? UClassLiteralExpression ?: return
        val receiverExpression = classLiteral.expression ?: return
        if (!receiverExpression.isTypeReceiver()) return

        val literalClass = (classLiteral.type as? PsiClassType)?.resolve()
        val typeText = classLiteral.classOfTypeText(context, literalClass) ?: return
        val isWrapperClass = literalClass?.qualifiedName in JAVA_WRAPPER_CLASSES
        val isKotlinPrimitive = isWrapperClass && classLiteral.receiverName() in KOTLIN_PRIMITIVE_TYPES &&
            classLiteral.resolveReceiverTypeAlias() == null
        val replacement = when (selectorName) {
            JAVA_CLASS_LITERAL ->
                if (isWrapperClass && !isKotlinPrimitive) "$CLASS_OF<$typeText>($PRIMITIVE_TYPE_PARAMETER = false)"
                else "$CLASS_OF<$typeText>()"
            JAVA_CLASS_PRIMITIVE_TYPE -> if (isWrapperClass) "$CLASS_OF<$typeText>()" else return
            JAVA_CLASS_OBJECT_TYPE -> "$CLASS_OF<$typeText>($PRIMITIVE_TYPE_PARAMETER = false)"
            else -> return
        }

        context.report(
            issue = ISSUE,
            scope = this,
            location = context.getLocation(this),
            message = "Can be replaced with `$replacement`",
            quickfixData = buildReplaceFix("Replace with 'classOf'", replacement, CLASS_OF_IMPORT)
        )
    }

    private fun UExpression.isTypeReceiver(): Boolean = when (this) {
        is UParenthesizedExpression -> expression.isTypeReceiver()
        is UThisExpression, is USuperExpression -> false
        is UCallExpression -> resolve() == null
        is UResolvable -> resolve().let { it !is PsiVariable && it !is PsiMethod }
        else -> false
    }

    private fun UClassLiteralExpression.receiverPsi() =
        (sourcePsi as? KtClassLiteralExpression)?.receiverExpression?.let { KtPsiUtil.safeDeparenthesize(it) }

    private fun UClassLiteralExpression.receiverNameReference() = when (val receiver = receiverPsi()) {
        is KtNameReferenceExpression -> receiver
        is KtDotQualifiedExpression -> receiver.selectorExpression as? KtNameReferenceExpression
        else -> null
    }

    private fun UClassLiteralExpression.receiverName() = receiverNameReference()?.getReferencedName()

    private fun UClassLiteralExpression.resolveReceiverTypeAlias() =
        receiverNameReference()?.references?.firstNotNullOfOrNull { it.resolve() } as? KtTypeAlias

    private fun UClassLiteralExpression.classOfTypeText(context: JavaContext, literalClass: PsiClass?): String? {
        val receiver = receiverPsi() ?: return null
        if (receiverName() == "Nothing") return null
        if (receiver is KtCallExpression) return receiver.text
        if (literalClass == null) return null
        val typeAlias = resolveReceiverTypeAlias()
        if (typeAlias?.getTypeReference()?.text?.trim() == "Nothing") return null
        if (typeAlias == null && literalClass.hasEnclosingTypeParameters(context)) return null
        val typeParameterCount = typeAlias?.typeParameters?.size ?: literalClass.typeParameters.size
        if (typeAlias == null && typeParameterCount > 0 &&
            receiverName()?.removePrefix("Mutable") != literalClass.name
        ) return null
        if (typeParameterCount == 0) return receiver.text

        return "${receiver.text}<${List(typeParameterCount) { "*" }.joinToString()}>"
    }

    private fun PsiClass.hasEnclosingTypeParameters(context: JavaContext): Boolean {
        var current: PsiClass = this
        while (!context.evaluator.isStatic(current)) {
            val enclosing = current.containingClass ?: return false
            if (enclosing.typeParameters.isNotEmpty()) return true
            current = enclosing
        }
        return false
    }

    private fun UCallExpression.reportAssignableFrom(context: JavaContext) {
        val (target, receiverText, argumentText) = assignableFromTarget(context) ?: return
        // The negated form is reported by reportNotAssignableFrom.
        if (target.parentLogicalNot() != null) return
        val replacement = target.wrapInfixForParent("$argumentText $IS_SUBCLASS_OF $receiverText")

        context.report(
            issue = ISSUE,
            scope = target,
            location = context.getLocation(target),
            message = if (assignableFromFixIsSafe()) "Can be replaced with `$replacement`" else "Consider using `Class.$IS_SUBCLASS_OF()`",
            quickfixData = if (assignableFromFixIsSafe())
                buildReplaceFix("Replace with 'isSubclassOf'", replacement, IS_SUBCLASS_OF_IMPORT)
            else null
        )
    }

    private fun UPrefixExpression.reportNotAssignableFrom(context: JavaContext) {
        if (operator != UastPrefixOperator.LOGICAL_NOT) return
        val call = (operand.unwrapParentheses() as? UQualifiedReferenceExpression)?.selector as? UCallExpression ?: return
        val (_, receiverText, argumentText) = call.assignableFromTarget(context) ?: return
        val replacement = wrapInfixForParent("$argumentText $IS_NOT_SUBCLASS_OF $receiverText")

        context.report(
            issue = ISSUE,
            scope = this,
            location = context.getLocation(this),
            message = if (call.assignableFromFixIsSafe()) "Can be replaced with `$replacement`" else "Consider using `Class.$IS_NOT_SUBCLASS_OF()`",
            quickfixData = if (call.assignableFromFixIsSafe())
                buildReplaceFix("Replace with 'isNotSubclassOf'", replacement, IS_NOT_SUBCLASS_OF_IMPORT)
            else null
        )
    }

    private fun UCallExpression.assignableFromFixIsSafe(): Boolean {
        val qualified = uastParent as? UQualifiedReferenceExpression ?: return false
        // The infix form reverses the operands, so only reorder non-throwing stable reads.
        return listOf(qualified.receiver, valueArguments.single()).all {
            it.isStableClassLoadingArgument() && it.isDefinitelyNonNull()
        }
    }

    private fun UCallExpression.assignableFromTarget(context: JavaContext): Triple<UQualifiedReferenceExpression, String, String>? {
        if (methodName != JAVA_CLASS_IS_ASSIGNABLE_FROM) return null
        val method = resolve() ?: return null
        if (!context.evaluator.isMemberInClass(method, JAVA_CLASS)) return null
        val qualified = (uastParent as? UQualifiedReferenceExpression)?.takeIf { it.selector == this } ?: return null
        if (qualified.accessType.name == "?.") return null
        val argument = valueArguments.singleOrNull() ?: return null
        if (argument.isNullableType()) return null

        return Triple(qualified, qualified.receiver.operandText(), argument.operandText())
    }

    private fun UQualifiedReferenceExpression.reportHasInterfaces(context: JavaContext) {
        val call = selector as? UCallExpression ?: return
        if (call.valueArgumentCount != 0) return
        val receiverText = receiver.interfacesReceiverText(context) ?: return
        val replacement = when (call.methodName) {
            JAVA_COLLECTION_IS_NOT_EMPTY -> "$receiverText.$HAS_INTERFACES"
            // The negated form is reported by UPrefixExpression.reportHasInterfaces.
            JAVA_COLLECTION_IS_EMPTY -> if (parentLogicalNot() == null) "!$receiverText.$HAS_INTERFACES" else return
            else -> return
        }
        reportHasInterfaces(context, this, wrapForParent(replacement))
    }

    private fun UBinaryExpression.reportHasInterfaces(context: JavaContext) {
        val size = leftOperand as? UQualifiedReferenceExpression ?: return
        if (size.selector.asSourceString() != JAVA_COLLECTION_SIZE) return
        if ((rightOperand as? ULiteralExpression)?.value != 0) return
        val receiverText = size.receiver.interfacesReceiverText(context) ?: return
        val replacement = when (operator) {
            UastBinaryOperator.GREATER, UastBinaryOperator.NOT_EQUALS -> "$receiverText.$HAS_INTERFACES"
            UastBinaryOperator.EQUALS -> "!$receiverText.$HAS_INTERFACES"
            else -> return
        }
        reportHasInterfaces(context, this, wrapForParent(replacement))
    }

    private fun UPrefixExpression.reportHasInterfaces(context: JavaContext) {
        if (operator != UastPrefixOperator.LOGICAL_NOT) return
        val qualified = operand.unwrapParentheses() as? UQualifiedReferenceExpression ?: return
        val call = qualified.selector as? UCallExpression ?: return
        if (call.methodName != JAVA_COLLECTION_IS_EMPTY || call.valueArgumentCount != 0) return
        val receiverText = qualified.receiver.interfacesReceiverText(context) ?: return
        reportHasInterfaces(context, this, wrapForParent("$receiverText.$HAS_INTERFACES"))
    }

    private fun reportHasInterfaces(context: JavaContext, scope: UExpression, replacement: String) {
        context.report(
            issue = ISSUE,
            scope = scope,
            location = context.getLocation(scope),
            message = "Can be replaced with `$replacement`",
            quickfixData = buildReplaceFix("Replace with 'hasInterfaces'", replacement, HAS_INTERFACES_IMPORT)
        )
    }

    private fun UExpression.interfacesReceiverText(context: JavaContext): String? {
        val interfaces = this as? UQualifiedReferenceExpression ?: return null
        if (!interfaces.selector.isMethodOf(context, JAVA_CLASS, JAVA_CLASS_GET_INTERFACES)) return null
        return interfaces.receiver.operandText()
    }

    private fun UCallExpression.reportModifier(context: JavaContext) {
        val propertyName = methodName?.takeIf { it in MODIFIER_PROPERTIES } ?: return
        val method = resolve() ?: return
        if (!context.evaluator.isMemberInClass(method, JAVA_REFLECT_MODIFIER_CLASS)) return
        val argument = valueArguments.singleOrNull()?.unwrapParentheses() as? UQualifiedReferenceExpression ?: return
        if (argument.accessType.name == "?.") return
        if (argument.selector.asSourceString() != JAVA_MODIFIERS_PROPERTY) return

        // Only Class and Member have the modifier extensions.
        val receiverClass = (argument.receiver.getExpressionType() as? PsiClassType)?.resolve() ?: return
        val receiverName = receiverClass.qualifiedName
        val isSupported = when (propertyName) {
            MODIFIER_IS_PUBLIC, MODIFIER_IS_PRIVATE, MODIFIER_IS_PROTECTED ->
                receiverName == JAVA_CLASS || context.evaluator.implementsInterface(receiverClass, JAVA_REFLECT_MEMBER_CLASS, false)
            MODIFIER_IS_STATIC, MODIFIER_IS_FINAL ->
                receiverName == JAVA_CLASS || receiverName == JAVA_REFLECT_FIELD_CLASS || receiverName == JAVA_REFLECT_METHOD_CLASS
            MODIFIER_IS_ABSTRACT -> receiverName == JAVA_CLASS || receiverName == JAVA_REFLECT_METHOD_CLASS
            MODIFIER_IS_SYNCHRONIZED, MODIFIER_IS_NATIVE -> receiverName == JAVA_REFLECT_METHOD_CLASS
            MODIFIER_IS_VOLATILE, MODIFIER_IS_TRANSIENT -> receiverName == JAVA_REFLECT_FIELD_CLASS
            else -> false
        }
        if (!isSupported) return
        val replacement = "${argument.receiver.operandText()}.$propertyName"

        context.report(
            issue = ISSUE,
            scope = this,
            location = context.getLocation(this),
            message = "Can be replaced with `$replacement`",
            quickfixData = buildReplaceFix("Replace with '$propertyName'", replacement, "$EXTENSION_PACKAGE_NAME.$propertyName")
        )
    }

    private fun UBinaryExpression.reportIsAccessible(context: JavaContext) {
        if (operator != UastBinaryOperator.ASSIGN) return
        if ((rightOperand as? ULiteralExpression)?.value != true) return
        val makeAccessible = leftOperand.unwrapParentheses().makeAccessibleReplacement(context) ?: return
        // An assignment has no value, keep the result of the lambda as Unit if it may be used.
        val isUsedResult = resultOfLambda()?.isPassedAsUnitFunction(context) == false
        val replacement = if (isUsedResult) "$makeAccessible.let {}" else makeAccessible

        context.report(
            issue = ISSUE,
            scope = this,
            location = context.getLocation(this),
            message = "Can be replaced with `$replacement`",
            quickfixData = buildReplaceFix("Replace with 'makeAccessible'", replacement, MAKE_ACCESSIBLE_IMPORT)
        )
    }

    private fun UExpression.makeAccessibleReplacement(context: JavaContext): String? {
        val property = when (this) {
            is USimpleNameReferenceExpression -> this.takeIf { identifier == JAVA_ACCESSIBLE_PROPERTY }
            is UQualifiedReferenceExpression -> selector.takeIf { it.asSourceString() == JAVA_ACCESSIBLE_PROPERTY }
            else -> null
        } ?: return null
        val declaringClass = when (val resolved = (property as? UResolvable)?.resolve()) {
            is PsiMethod -> resolved.containingClass
            is PsiField -> resolved.containingClass
            else -> null
        } ?: return null
        if (!context.evaluator.extendsClass(declaringClass, JAVA_REFLECT_ACCESSIBLE_OBJECT_CLASS, false)) return null

        return when (this) {
            is UQualifiedReferenceExpression -> {
                val receiverClass = (receiver.getExpressionType() as? PsiClassType)?.resolve() ?: return null
                if (!context.evaluator.implementsInterface(receiverClass, JAVA_REFLECT_MEMBER_CLASS, false)) return null
                "${receiver.operandText()}.$MAKE_ACCESSIBLE()"
            }
            else -> "$MAKE_ACCESSIBLE()"
        }
    }

    private fun UQualifiedReferenceExpression.reportClassForNameOrNull(context: JavaContext) {
        val forName = runCatchingClassForName(context) ?: return
        val replacement = forName.classForNameReplacement(TO_CLASS_OR_NULL)?.let { wrapForParent(it) }
        reportClassLoading(context, this, TO_CLASS_OR_NULL, replacement)
    }

    private fun UQualifiedReferenceExpression.runCatchingClassForName(context: JavaContext): UCallExpression? {
        val call = selector as? UCallExpression ?: return null
        if (call.methodName != KOTLIN_RESULT_GET_OR_NULL || call.valueArgumentCount != 0) return null
        if (call.resolve()?.containingClass?.qualifiedName != "kotlin.Result") return null
        val runCatching = receiver.findClassForNameCall() ?: return null
        if (runCatching.methodName != KOTLIN_RUN_CATCHING) return null
        val method = runCatching.resolve() ?: return null
        if (method.containingClass?.qualifiedName != "kotlin.ResultKt") return null
        if (method.parameterList.parametersCount != 1 && runCatching.receiver != null) return null
        val lambda = runCatching.valueArguments.singleOrNull() as? ULambdaExpression ?: return null
        // Explicit returns carry control flow that a whole-wrapper replacement must not remove.
        val result = (lambda.body as? UBlockExpression)?.expressions?.singleOrNull() ?: lambda.body
        if (result is UReturnExpression && result.sourcePsi != null) return null
        val forName = lambda.singleExpression()?.findClassForNameCall() ?: return null
        return forName.takeIf { it.isClassForName(context) }
    }

    private fun UQualifiedReferenceExpression.reportGenericSuperclassTypeArguments(context: JavaContext) {
        if (!selector.isMethodOf(context, JAVA_REFLECT_PARAMETERIZED_TYPE_CLASS, JAVA_PARAMETERIZED_TYPE_GET_ACTUAL_TYPE_ARGUMENTS)) return
        val genericSuperclass = receiver.parameterizedTypeCastOperand()?.unwrapParentheses() as? UQualifiedReferenceExpression ?: return
        if (!genericSuperclass.selector.isMethodOf(context, JAVA_CLASS, JAVA_CLASS_GET_GENERIC_SUPERCLASS)) return
        context.report(
            issue = ISSUE,
            scope = this,
            location = context.getLocation(this),
            message = "Consider using `Class.$GENERIC_SUPERCLASS_TYPE_ARGUMENTS()`"
        )
    }

    private fun UExpression.parameterizedTypeCastOperand(): UExpression? {
        val cast = unwrapParentheses() as? UBinaryExpressionWithType ?: return null
        if (cast.operationKind != UastBinaryExpressionWithTypeKind.TypeCast.INSTANCE) return null
        if (cast.type.canonicalText != JAVA_REFLECT_PARAMETERIZED_TYPE_CLASS) return null

        return cast.operand
    }

    private fun UCallExpression.enclosingRunCatchingGetOrNull(context: JavaContext): UQualifiedReferenceExpression? {
        val lambda = generateSequence(uastParent) { it.uastParent }.firstOrNull { it is ULambdaExpression } as? ULambdaExpression ?: return null
        val runCatching = lambda.uastParent as? UCallExpression ?: return null
        val qualified = runCatching.directCallExpression().uastParent as? UQualifiedReferenceExpression ?: return null
        return qualified.takeIf { it.runCatchingClassForName(context) == this }
    }
}