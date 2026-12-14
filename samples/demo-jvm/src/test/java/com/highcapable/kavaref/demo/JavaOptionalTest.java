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
import com.highcapable.kavaref.condition.base.MemberCondition;
import com.highcapable.kavaref.extension.TypeRef;
import com.highcapable.kavaref.runtime.KavaRefRuntime;

import org.hamcrest.Matcher;
import org.junit.Assert;
import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import kotlin.Unit;

/**
 * Java optional resolution and logging configuration run in an isolated JVM without changing the suite's logger.
 */
public class JavaOptionalTest {

    @Test
    public void optionalModesAndLogLevelsPreserveResolutionResults() throws Exception {
        var classes = List.of(JavaOptionalTest.class, KavaRef.class, MemberCondition.class, TypeRef.class,
                Unit.class, Assert.class, Matcher.class);
        var locations = new ArrayList<String>();
        for (var type : classes) {
            locations.add(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toString());
        }
        var classpath = locations.stream().distinct().collect(Collectors.joining(File.pathSeparator));
        var java = Path.of(System.getProperty("java.home"), "bin", "java").toString();

        var process = new ProcessBuilder(java, "-cp", classpath, JavaOptionalTest.class.getName()).redirectErrorStream(true).start();
        var output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        var exit = process.waitFor();

        Assert.assertEquals(output, 0, exit);
        Assert.assertTrue(output, output.contains("Java optional logging passed"));
    }

    @SuppressWarnings("NullableProblems")
    public static void main(String[] args) {
        var warnings = new ArrayList<String>();
        KavaRef.setLogger(new KavaRefRuntime.Logger() {
            @Override
            public String getTag() {
                return "JavaOptional";
            }

            @Override
            public void debug(Object msg, Throwable throwable) {
                Assert.fail("Unexpected debug log");
            }

            @Override
            public void info(Object msg, Throwable throwable) {
                Assert.fail("Unexpected info log");
            }

            @Override
            public void warn(Object msg, Throwable throwable) {
                Assert.assertNull(throwable);
                warnings.add(String.valueOf(msg));
            }

            @Override
            public void error(Object msg, Throwable throwable) {
                Assert.fail("Unexpected error log");
            }
        });
        KavaRef.setLogLevel(KavaRefRuntime.LogLevel.WARN);
        var scope = KavaRef.resolveClass(JavaApiFixtures.class);

        Assert.assertThrows(NoSuchMethodException.class, () -> scope.method().name("absent").build());
        Assert.assertThrows(NoSuchFieldException.class, () -> scope.field().name("absent").build());
        Assert.assertThrows(NoSuchMethodException.class, () -> scope.constructor().parameters(int.class).build());
        Assert.assertTrue(warnings.isEmpty());

        assertEmptyResolutions(scope.optional());
        Assert.assertEquals(3, warnings.size());
        Assert.assertTrue(warnings.get(0).contains("No method found"));
        Assert.assertTrue(warnings.get(1).contains("No field found"));
        Assert.assertTrue(warnings.get(2).contains("No constructor found"));

        assertEmptyResolutions(scope.optional(true));
        Assert.assertEquals(3, warnings.size());
        assertEmptyResolutions(scope.optional(false));
        Assert.assertEquals(6, warnings.size());

        KavaRef.setLogLevel(KavaRefRuntime.LogLevel.OFF);
        Assert.assertEquals(KavaRefRuntime.LogLevel.OFF, KavaRef.getLogLevel());
        assertEmptyResolutions(scope);
        Assert.assertEquals(6, warnings.size());
        Assert.assertThrows(NoSuchFieldException.class,
                () -> KavaRef.resolveClass(JavaApiFixtures.class).field().name("absent").build());

        KavaRef.setLogLevel(KavaRefRuntime.LogLevel.WARN);
        Assert.assertEquals(KavaRefRuntime.LogLevel.WARN, KavaRef.getLogLevel());
        assertEmptyResolutions(scope);
        Assert.assertEquals(9, warnings.size());
        System.out.println("Java optional logging passed");
    }

    private static void assertEmptyResolutions(KavaRef.MemberScope<JavaApiFixtures> scope) {
        Assert.assertTrue(scope.method().name("absent").build().isEmpty());
        Assert.assertTrue(scope.field().name("absent").build().isEmpty());
        Assert.assertTrue(scope.constructor().parameters(int.class).build().isEmpty());
    }
}