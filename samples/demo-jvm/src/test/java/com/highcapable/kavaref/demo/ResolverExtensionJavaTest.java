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
 * This file is created by fankes on 2026/12/2.
 */
package com.highcapable.kavaref.demo;

import com.highcapable.kavaref.resolver.ConstructorResolver;
import com.highcapable.kavaref.resolver.FieldResolver;
import com.highcapable.kavaref.resolver.MethodResolver;
import com.highcapable.kavaref.resolver.extension.MemberResolverUtils;

import org.junit.Assert;
import org.junit.Test;

/**
 * Java callers can wrap native members and use them to construct, invoke and update objects.
 */
public class ResolverExtensionJavaTest {

    @Test
    public void nativeMembersCanBeUsedFromJava() throws ReflectiveOperationException {
        ConstructorResolver<HandlerFixtures.Target> constructor = MemberResolverUtils.createResolver(
                HandlerFixtures.Target.class.getDeclaredConstructor(String.class));
        MethodResolver<Object> method = MemberResolverUtils.createResolver(
                HandlerFixtures.Target.class.getDeclaredMethod("greet", String.class));
        FieldResolver<Object> field = MemberResolverUtils.createResolver(
                HandlerFixtures.Target.class.getDeclaredField("value"));

        HandlerFixtures.Target target = constructor.create("java");
        method.of(target);
        field.of(target);
        field.set("updated from Java");

        Assert.assertEquals("hi java", method.invoke("hi "));
        Assert.assertEquals("updated from Java", field.get());
    }
}