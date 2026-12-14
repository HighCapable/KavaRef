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
 * This file is created by fankes on 2026/12/14.
 */
package com.highcapable.kavaref.demo;

import com.highcapable.kavaref.KavaRef;
import com.highcapable.kavaref.condition.extension.MemberConditionUtils;
import com.highcapable.kavaref.condition.matcher.WildcardTypeMatcher;
import com.highcapable.kavaref.condition.matcher.base.TypeMatcher;
import com.highcapable.kavaref.condition.matcher.extension.TypeMatcherUtils;
import com.highcapable.kavaref.condition.type.Modifiers;
import com.highcapable.kavaref.condition.type.VagueType;
import com.highcapable.kavaref.extension.TypeRef;

import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;

import kotlin.jvm.functions.Function1;

/**
 * Java predicates preserve overload selection, matching and failure behavior through the Builder API.
 */
public class JavaPredicateTest {

    @Test
    public void wildcardUpperBoundConstructorsKeepLowerBoundsEmpty() {
        var upper = ((ParameterizedType) new TypeRef<List<? extends Number>>() {
        }.getType()).getActualTypeArguments()[0];
        var lower = ((ParameterizedType) new TypeRef<List<? super Number>>() {
        }.getType()).getActualTypeArguments()[0];
        var unbounded = ((ParameterizedType) new TypeRef<List<?>>() {
        }.getType()).getActualTypeArguments()[0];
        var number = TypeMatcherUtils.toTypeMatcher(Number.class);
        var upperMatcher = new WildcardTypeMatcher(List.of(number));
        var lowerMatcher = new WildcardTypeMatcher(
                List.of(TypeMatcherUtils.toTypeMatcher(Object.class)), List.of(number));

        Assert.assertTrue(upperMatcher.matches(upper));
        Assert.assertFalse(upperMatcher.matches(lower));
        Assert.assertFalse(upperMatcher.matches(unbounded));
        Assert.assertFalse(new WildcardTypeMatcher(List.of(TypeMatcherUtils.toTypeMatcher(String.class))).matches(upper));
        Assert.assertTrue(lowerMatcher.matches(lower));
        Assert.assertFalse(lowerMatcher.matches(upper));
        Assert.assertTrue(new WildcardTypeMatcher().matches(unbounded));
        Assert.assertFalse(new WildcardTypeMatcher().matches(upper));
    }

    @Test
    public void genericSettersSelectMethodAndFieldPredicates() {
        Type target = new TypeRef<List<String>>() {
        }.getType();
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);
        var method = scope.method();
        var field = scope.field();
        method.setGenericReturnTypeCondition(type -> type.equals(target));
        field.setGenericTypeCondition(type -> type.equals(target));

        Assert.assertEquals(List.of("strings"), method.build().stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("strings"), field.build().stream().map(result -> result.getSelf().getName()).toList());
    }

    @Test
    public void explicitFunctionValuesKeepPredicateCallsChainable() {
        Type target = new TypeRef<List<Integer>>() {
        }.getType();
        Function1<Type, Boolean> predicate = type -> type.equals(target);
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);

        var methods = scope.method().genericReturnType(predicate).build();
        var fields = scope.field().genericType(predicate).build();

        Assert.assertEquals(List.of("integers"), methods.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("integers"), fields.stream().map(result -> result.getSelf().getName()).toList());
    }

    @Test
    public void genericMatchersAndPredicatesBothConstrainCandidates() {
        Type target = new TypeRef<List<String>>() {
        }.getType();
        TypeMatcher matcher = type -> type.equals(target);
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class).optional(true);
        var method = scope.method().genericReturnType(matcher);
        var field = scope.field().genericType(matcher);
        method.setGenericReturnTypeCondition(type -> true);
        field.setGenericTypeCondition(type -> true);

        Assert.assertEquals(List.of("strings"), method.build().stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("strings"), field.build().stream().map(result -> result.getSelf().getName()).toList());

        method.setGenericReturnTypeCondition(type -> !type.equals(target));
        field.setGenericTypeCondition(type -> !type.equals(target));

        Assert.assertTrue(method.build().isEmpty());
        Assert.assertTrue(field.build().isEmpty());
    }

    @Test
    public void methodPredicateFailuresRejectCandidatesAndReportReasons() {
        var method = KavaRef.resolveClass(JavaPredicateFixtures.class).method();
        method.setGenericReturnTypeCondition(type -> {
            throw new IllegalArgumentException("method predicate failed");
        });

        var failure = Assert.assertThrows(NoSuchMethodException.class, method::build);

        Assert.assertTrue(failure.getMessage().contains("method predicate failed"));
    }

    @Test
    public void fieldPredicateFailuresRejectCandidatesAndReportReasons() {
        var field = KavaRef.resolveClass(JavaPredicateFixtures.class).field();
        field.setGenericTypeCondition(type -> {
            throw new IllegalArgumentException("field predicate failed");
        });

        var failure = Assert.assertThrows(NoSuchFieldException.class, field::build);

        Assert.assertTrue(failure.getMessage().contains("field predicate failed"));
    }

    @Test
    public void explicitFunctionFailuresUsePredicateDiagnostics() {
        Function1<Type, Boolean> predicate = type -> {
            throw new IllegalArgumentException("function predicate failed");
        };
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);

        var methodFailure = Assert.assertThrows(NoSuchMethodException.class,
                () -> scope.method().genericReturnType(predicate).build());
        var fieldFailure = Assert.assertThrows(NoSuchFieldException.class,
                () -> scope.field().genericType(predicate).build());

        Assert.assertTrue(methodFailure.getMessage().contains("function predicate failed"));
        Assert.assertTrue(fieldFailure.getMessage().contains("function predicate failed"));
    }

    @Test
    public void matcherFailuresPropagateWithoutBecomingMissingMembers() {
        var cause = new IllegalArgumentException("matcher failed");
        TypeMatcher matcher = type -> {
            throw cause;
        };
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);

        var methodFailure = Assert.assertThrows(IllegalArgumentException.class,
                () -> scope.method().genericReturnType(matcher).build());
        var fieldFailure = Assert.assertThrows(IllegalArgumentException.class,
                () -> scope.field().genericType(matcher).build());

        Assert.assertSame(cause, methodFailure);
        Assert.assertSame(cause, fieldFailure);
    }

    @Test
    public void genericParameterLambdasFilterListsWhileMatchersOccupyPositions() {
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);
        TypeMatcher matcher = type -> true;

        var predicate = scope.method().genericParameters(types -> true).build();
        var singleMatcher = scope.method().genericParameters(matcher).build();
        var vague = scope.method().genericParameters(VagueType.INSTANCE).build();
        var negative = scope.method().genericParametersNot(type -> true).build();

        Assert.assertEquals(List.of("integers", "none", "pair", "strings"),
                predicate.stream().map(result -> result.getSelf().getName()).sorted().toList());
        Assert.assertEquals(List.of("integers", "strings"),
                singleMatcher.stream().map(result -> result.getSelf().getName()).sorted().toList());
        Assert.assertEquals(List.of("integers", "strings"),
                vague.stream().map(result -> result.getSelf().getName()).sorted().toList());
        Assert.assertEquals(List.of("none", "pair"),
                negative.stream().map(result -> result.getSelf().getName()).sorted().toList());
    }

    @Test
    public void genericExceptionLambdasDoNotImplyOneDeclaredException() {
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);
        TypeMatcher matcher = type -> true;

        var predicate = scope.method().genericExceptionTypes(types -> true).build();
        var singleMatcher = scope.method().genericExceptionTypes(matcher).build();
        var vague = scope.method().genericExceptionTypes(VagueType.INSTANCE).build();

        Assert.assertEquals(List.of("integers", "none", "pair", "strings"),
                predicate.stream().map(result -> result.getSelf().getName()).sorted().toList());
        Assert.assertEquals(List.of("none"), singleMatcher.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("none"), vague.stream().map(result -> result.getSelf().getName()).toList());
    }

    @Test
    public void typeParameterLambdasDoNotImplyOneDeclaredVariable() {
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);
        TypeMatcher matcher = type -> true;

        var predicate = scope.method().typeParameters(types -> true).build();
        var singleMatcher = scope.method().typeParameters(matcher).build();
        var vague = scope.method().typeParameters(VagueType.INSTANCE).build();

        Assert.assertEquals(List.of("integers", "none", "pair", "strings"),
                predicate.stream().map(result -> result.getSelf().getName()).sorted().toList());
        Assert.assertEquals(List.of("none"), singleMatcher.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("none"), vague.stream().map(result -> result.getSelf().getName()).toList());
    }

    @Test
    public void fixedNegativeAndEmptyConditionsComposeWithPredicates() {
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);

        var fixed = scope.method().parameters(String.class).modifiers(Modifiers.PUBLIC)
                .name(name -> name.startsWith("str")).build();
        var negative = scope.method().parametersNot(String.class).modifiersNot(Modifiers.STATIC)
                .name(name -> name.equals("integers")).build();
        var empty = scope.method().emptyGenericParameters().typeParameters(types -> types.size() == 1).build();

        Assert.assertEquals(List.of("strings"), fixed.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("integers"), negative.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("none"), empty.stream().map(result -> result.getSelf().getName()).toList());
    }

    @Test
    public void singleAndDoubleArgumentPredicatesConstrainTheSameResolution() {
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);

        var methods = scope.method().parameters(types -> types.size() == 1)
                .parameters((types, parameters) -> types.contains(String.class)
                        && parameters.stream().anyMatch(parameter -> parameter.getType().equals(String.class)))
                .build();

        Assert.assertEquals(List.of("strings"), methods.stream().map(result -> result.getSelf().getName()).toList());
    }

    @Test
    public void copiedPredicatesCanBeMergedWithoutChangingTheOriginal() {
        Type strings = new TypeRef<List<String>>() {
        }.getType();
        Type integers = new TypeRef<List<Integer>>() {
        }.getType();
        var scope = KavaRef.resolveClass(JavaPredicateFixtures.class);
        var original = scope.method().parameters(types -> types.size() == 1);
        original.setGenericReturnTypeCondition(type -> type.equals(strings));
        var copy = original.copy();
        var other = scope.method();
        other.setGenericReturnTypeCondition(type -> type.equals(integers) || type.equals(void.class));

        MemberConditionUtils.mergeWith(copy, other);

        Assert.assertEquals(List.of("strings"), original.build().stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("integers"), scope.method(copy).stream().map(result -> result.getSelf().getName()).toList());

        copy.modifiersNot(Modifiers.PUBLIC);
        scope.optional(true);

        Assert.assertTrue(copy.build().isEmpty());
        Assert.assertEquals(List.of("strings"), original.build().stream().map(result -> result.getSelf().getName()).toList());
    }
}