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
import com.highcapable.kavaref.resolver.ConstructorResolver;
import com.highcapable.kavaref.resolver.FieldResolver;
import com.highcapable.kavaref.resolver.MethodResolver;
import com.highcapable.kavaref.resolver.processor.MemberProcessor;

import org.junit.Assert;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Java processor and handler overrides control member resolution and result operations.
 */
@SuppressWarnings("NullableProblems")
public class JavaExtensionTest {

    @Test
    public void processorsSelectUsableMembersIncludingGenericConstructors() {
        var processor = new MemberProcessor.Resolver() {
            @Override
            public <T> List<Method> getDeclaredMethods(Class<T> declaringClass) {
                return super.getDeclaredMethods(declaringClass).stream().filter(method -> method.getName().equals("greet")).toList();
            }

            @Override
            public <T> List<Field> getDeclaredFields(Class<T> declaringClass) {
                return super.getDeclaredFields(declaringClass).stream().filter(field -> field.getName().equals("value")).toList();
            }

            @Override
            public <T> List<Constructor<T>> getDeclaredConstructors(Class<T> declaringClass) {
                return super.getDeclaredConstructors(declaringClass).stream()
                        .filter(constructor -> List.of(constructor.getParameterTypes()).equals(List.of(String.class))).toList();
            }
        };
        var scope = KavaRef.resolveClass(JavaApiFixtures.class).processor(processor);

        var constructors = scope.constructor().build();
        var target = constructors.get(0).create("processor");
        var methods = scope.method().build();
        var fields = scope.field().build();
        fields.get(0).of(target).set("selected");

        Assert.assertEquals(1, constructors.size());
        Assert.assertEquals(List.of("greet"), methods.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals(List.of("value"), fields.stream().map(result -> result.getSelf().getName()).toList());
        Assert.assertEquals("hi selected", methods.get(0).of(target).invoke("hi "));
    }

    @Test
    public void explicitProcessorsOverrideGlobalSelection() {
        var previous = MemberProcessor.getGlobalResolver();
        var empty = new MemberProcessor.Resolver() {
            @Override
            public <T> List<Method> getDeclaredMethods(Class<T> declaringClass) {
                return List.of();
            }

            @Override
            public <T> List<Field> getDeclaredFields(Class<T> declaringClass) {
                return List.of();
            }

            @Override
            public <T> List<Constructor<T>> getDeclaredConstructors(Class<T> declaringClass) {
                return List.of();
            }
        };
        var scope = KavaRef.resolveClass(JavaApiFixtures.class).optional(true);
        var pending = scope.method().name("staticValue");
        var explicit = KavaRef.resolveClass(JavaApiFixtures.class).processor(new MemberProcessor.Resolver());
        try {
            MemberProcessor.setGlobalResolver(empty);

            Assert.assertTrue(pending.build().isEmpty());
            Assert.assertTrue(scope.field().build().isEmpty());
            Assert.assertTrue(scope.constructor().build().isEmpty());
            Assert.assertEquals("static", explicit.method().name("staticValue").build().get(0).invoke());
            var target = explicit.constructor().emptyParameters().build().get(0).create();
            Assert.assertEquals("default", explicit.field().name("value").build().get(0).of(target).get());

            MemberProcessor.setGlobalResolver(new MemberProcessor.Resolver());

            Assert.assertEquals("static", pending.build().get(0).invoke());
        } finally {
            MemberProcessor.setGlobalResolver(previous);
        }
    }

    @Test
    public void methodHandlersKeepBindingsAndCopiesKeepHandlers() throws ReflectiveOperationException {
        var first = new JavaApiFixtures("first");
        var second = new JavaApiFixtures("second");
        var member = JavaApiFixtures.class.getDeclaredMethod("greet", String.class);
        var receivers = new ArrayList<>();
        var handler = new MethodResolver.Handler() {
            @Override
            public Object invoke(Method method, Object instance, Object[] args) {
                Assert.assertEquals(member, method);
                Assert.assertArrayEquals(new Object[]{"hi "}, args);
                receivers.add(instance);
                return "handled " + super.invoke(method, instance, args);
            }
        };
        var original = KavaRef.resolveObject(first).method().name("greet").build().get(0);

        var handled = original.withHandler(handler);
        var firstValue = handled.invoke("hi ");
        var secondValue = handled.copy().of(second).invoke("hi ");

        Assert.assertEquals("handled hi first", firstValue);
        Assert.assertEquals("handled hi second", secondValue);
        Assert.assertEquals(List.of(first, second), receivers);
        Assert.assertEquals("hi first", original.invoke("hi "));
    }

    @Test
    public void fieldHandlersReceiveReadsAndWritesOnBoundInstances() throws ReflectiveOperationException {
        var first = new JavaApiFixtures("first");
        var second = new JavaApiFixtures("second");
        var member = JavaApiFixtures.class.getDeclaredField("value");
        var operations = new ArrayList<String>();
        var receivers = new ArrayList<>();
        var handler = new FieldResolver.Handler() {
            @Override
            public Object get(Field field, Object instance) {
                Assert.assertEquals(member, field);
                operations.add("get");
                receivers.add(instance);
                return super.get(field, instance);
            }

            @Override
            public void set(Field field, Object instance, Object value) {
                Assert.assertEquals(member, field);
                operations.add("set " + value);
                receivers.add(instance);
                super.set(field, instance, "handled " + value);
            }
        };
        var original = KavaRef.resolveObject(first).field().name("value").build().get(0);

        var handled = original.withHandler(handler);
        handled.set("one");
        var firstValue = handled.get();
        var copy = handled.copy().of(second);
        copy.set("two");
        var secondValue = copy.get();

        Assert.assertEquals("handled one", firstValue);
        Assert.assertEquals("handled two", secondValue);
        Assert.assertEquals(List.of("set one", "get", "set two", "get"), operations);
        Assert.assertEquals(List.of(first, first, second, second), receivers);
        Assert.assertEquals("handled one", original.get());
    }

    @Test
    public void constructorHandlersReceiveNativeMembersAndArguments() throws ReflectiveOperationException {
        var member = JavaApiFixtures.class.getDeclaredConstructor(String.class);
        var arguments = new ArrayList<String>();
        var handler = new ConstructorResolver.Handler() {
            @Override
            public <T> T newInstance(Constructor<T> constructor, Object[] args) {
                Assert.assertEquals(member, constructor);
                Assert.assertArrayEquals(new Object[]{"input"}, args);
                arguments.add((String) args[0]);
                return super.newInstance(constructor, new Object[]{"handled"});
            }
        };
        var original = KavaRef.resolveClass(JavaApiFixtures.class).constructor().parameters(String.class).build().get(0);

        var handled = original.withHandler(handler);
        var first = handled.create("input");
        var second = handled.copy().create("input");
        var plain = original.create("plain");

        Assert.assertEquals(List.of("input", "input"), arguments);
        Assert.assertEquals("hi handled", KavaRef.resolveObject(first).method().name("greet").build().get(0).invoke("hi "));
        Assert.assertEquals("hi handled", KavaRef.resolveObject(second).method().name("greet").build().get(0).invoke("hi "));
        Assert.assertEquals("hi plain", KavaRef.resolveObject(plain).method().name("greet").build().get(0).invoke("hi "));
    }

    @Test
    public void handlerFailuresPropagateStrictlyAndAreSuppressedByQuietCalls() {
        var cause = new IllegalStateException("handler failed");
        var handler = new MethodResolver.Handler() {
            @Override
            public Object invoke(Method method, Object instance, Object[] args) {
                throw cause;
            }
        };
        var method = KavaRef.resolveObject(new JavaApiFixtures()).method().name("greet").build().get(0).withHandler(handler);

        var failure = Assert.assertThrows(IllegalStateException.class, () -> method.invoke("hi "));

        Assert.assertSame(cause, failure);
        Assert.assertNull(method.invokeQuietly("hi "));
    }
}