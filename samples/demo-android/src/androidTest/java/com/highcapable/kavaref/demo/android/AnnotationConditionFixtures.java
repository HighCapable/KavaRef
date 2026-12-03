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
 * This file is created by fankes on 2026/10/9.
 */
package com.highcapable.kavaref.demo.android;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@SuppressWarnings("unused")
public class AnnotationConditionFixtures {

    @Retention(RetentionPolicy.RUNTIME)
    public @interface First {
    }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Second {
    }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Defaults {
        String[] names() default {"a", "b"};

        int[] numbers() default {1};

        int count() default 1;
    }

    @Defaults
    int defaultCount;

    @Defaults(count = 2)
    int doubleCount;

    AnnotationConditionFixtures() {
    }

    AnnotationConditionFixtures(@First @Second String first, String middle, @Second String last) {
    }

    @First
    @Second
    public void both() {
    }

    @First
    public void firstOnly() {
    }

    public void none() {
    }

    public void annotatedParameters(@First @Second String first, @Second String second) {
    }

    public static String staticValue() {
        return "static";
    }
}