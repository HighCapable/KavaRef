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
import com.highcapable.kavaref.condition.ConstructorCondition;
import com.highcapable.kavaref.condition.FieldCondition;
import com.highcapable.kavaref.condition.MethodCondition;
import com.highcapable.kavaref.condition.base.MemberCondition;

import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.InvocationTargetException;

/**
 * Java callers can resolve members through Builders and independent conditions, then use their results.
 */
public class JavaApiTest {

    @Test
    public void scopeBuildersCreateInvokeAndUpdateInstances() {
        var scope = KavaRef.resolveClass(JavaApiFixtures.class);

        var target = scope.constructor().parameters(String.class).build().get(0).create("builder");
        String greeting = scope.method().name("greet").parameters(String.class).returnType(String.class)
                .build().get(0).of(target).invokeTyped("hi ");
        var field = scope.field().name("value").type(String.class).build().get(0).of(target);
        field.set("updated");
        String value = field.getTyped();

        Assert.assertEquals("hi builder", greeting);
        Assert.assertEquals("updated", value);
        Assert.assertEquals("hi updated", scope.method().name("greet").build().get(0).of(target).invoke("hi "));
    }

    @Test
    public void scopesExecuteIndependentConditionsForAllMemberKinds() {
        var scope = KavaRef.resolveClass(JavaApiFixtures.class);
        var constructor = new ConstructorCondition<JavaApiFixtures>().emptyParameters();
        var method = new MethodCondition<JavaApiFixtures>().name("greet").parameters(String.class);
        var field = new FieldCondition<JavaApiFixtures>().name("value").type(String.class);

        var target = scope.constructor(constructor).get(0).create();
        var value = scope.field(field).get(0).of(target);
        value.set("independent");
        var greeting = scope.method(method).get(0).of(target).invoke("hi ");

        Assert.assertEquals("independent", value.get());
        Assert.assertEquals("hi independent", greeting);
    }

    @Test
    public void configurationFactoriesSupportDirectBuildForAllMemberKinds() {
        var configuration = MemberCondition.Configuration.createConfiguration(JavaApiFixtures.class);
        var constructor = new ConstructorCondition<JavaApiFixtures>().parameters(String.class);
        var target = constructor.build(configuration).get(0).create("configured");
        var bound = MemberCondition.Configuration.createConfiguration(JavaApiFixtures.class, target);
        var method = new MethodCondition<JavaApiFixtures>().name("greet");
        var field = new FieldCondition<JavaApiFixtures>().name("value");

        var greeting = method.build(bound).get(0).invoke("hi ");
        var value = field.build(bound).get(0);
        value.set("direct");

        Assert.assertEquals("hi configured", greeting);
        Assert.assertEquals("direct", value.get());
        Assert.assertEquals("hi direct", method.build().get(0).invoke("hi "));
        Assert.assertEquals("direct", field.build().get(0).get());
        var another = constructor.build().get(0).create("another");
        Assert.assertEquals("hi another", KavaRef.resolveObject(another).method().name("greet").build().get(0).invoke("hi "));
    }

    @Test
    public void configuredConditionsRejectReassignmentAndCopiesAcceptAnotherInstance() {
        var first = new JavaApiFixtures("first");
        var second = new JavaApiFixtures("second");
        var firstConfiguration = MemberCondition.Configuration.createConfiguration(JavaApiFixtures.class, first);
        var secondConfiguration = MemberCondition.Configuration.createConfiguration(JavaApiFixtures.class, second);
        var condition = new FieldCondition<JavaApiFixtures>().name("value");
        var original = condition.build(firstConfiguration).get(0);

        Assert.assertThrows(IllegalStateException.class, () -> condition.build(secondConfiguration));
        var copied = condition.copy().build(secondConfiguration).get(0);
        copied.set("copied");

        Assert.assertEquals("first", original.get());
        Assert.assertEquals("first", condition.build().get(0).get());
        Assert.assertEquals("copied", KavaRef.resolveObject(second).field().name("value").build().get(0).get());
    }

    @Test
    public void objectResolutionsBindResultsAndCopiesCanBindIndependently() {
        var first = new JavaApiFixtures("first");
        var second = new JavaApiFixtures("second");
        var scope = KavaRef.resolveObject(first);
        var method = scope.method().name("greet").build().get(0);
        var field = scope.field().name("value").build().get(0);

        Assert.assertThrows(IllegalStateException.class, () -> method.of(second));
        Assert.assertThrows(IllegalStateException.class, () -> field.of(second));
        String greeting = method.copy().of(second).invokeTyped("hi ");
        field.copy().of(second).set("copied");
        String original = field.getTyped();

        Assert.assertEquals("hi second", greeting);
        Assert.assertEquals("first", original);
        Assert.assertEquals("hi first", method.invoke("hi "));
        Assert.assertEquals("copied", KavaRef.resolveObject(second).field().name("value").build().get(0).get());
    }

    @Test
    public void staticResolutionResultsNeedNoInstanceBinding() {
        var method = KavaRef.resolveClass(JavaApiFixtures.class).method().name("staticValue").emptyParameters().build().get(0);

        String value = method.invokeTyped();

        Assert.assertEquals("static", value);
    }

    @Test
    public void targetExceptionsRetainNativeCausesAndQuietCallsReturnNull() {
        var method = KavaRef.resolveObject(new JavaApiFixtures()).method().name("fail").build().get(0);
        var constructor = KavaRef.resolveClass(JavaApiFixtures.class).constructor().parameters(String.class).build().get(0);

        var methodFailure = Assert.assertThrows(InvocationTargetException.class, method::invoke);
        var constructorFailure = Assert.assertThrows(InvocationTargetException.class, () -> constructor.create((Object) null));

        Assert.assertEquals(IllegalStateException.class, methodFailure.getCause().getClass());
        Assert.assertEquals("target failed", methodFailure.getCause().getMessage());
        Assert.assertEquals(IllegalArgumentException.class, constructorFailure.getCause().getClass());
        Assert.assertEquals("null value", constructorFailure.getCause().getMessage());
        Assert.assertNull(method.invokeQuietly());
        Assert.assertNull(constructor.createQuietly((Object) null));
    }

    @Test
    public void invalidArgumentsFailStrictOperationsButQuietOperationsPreserveState() {
        var target = new JavaApiFixtures("unchanged");
        var scope = KavaRef.resolveObject(target);
        var method = scope.method().name("greet").build().get(0);
        var field = scope.field().name("value").build().get(0);
        var constructor = scope.constructor().parameters(String.class).build().get(0);

        Assert.assertThrows(IllegalArgumentException.class, () -> method.invoke(1));
        Assert.assertThrows(IllegalArgumentException.class, () -> field.set(1));
        Assert.assertThrows(IllegalArgumentException.class, () -> constructor.create(1));
        Assert.assertNull(method.invokeQuietly(1));
        Assert.assertNull(constructor.createQuietly(1));
        field.setQuietly(1);

        Assert.assertEquals("unchanged", field.get());
    }
}