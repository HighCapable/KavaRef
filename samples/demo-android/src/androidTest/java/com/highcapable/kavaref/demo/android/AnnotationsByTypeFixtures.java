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
 * This file is created by fankes on 2026/12/4.
 */
package com.highcapable.kavaref.demo.android;

import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@SuppressWarnings("ALL")
public class AnnotationsByTypeFixtures {

    @Retention(RetentionPolicy.RUNTIME)
    @Repeatable(Marks.class)
    public @interface Mark {
        int value();
    }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Marks {
        Mark[] value();
    }

    @Retention(RetentionPolicy.RUNTIME)
    public @interface Other {
        int value();
    }

    @Mark(10)
    @Mark(20)
    int repeated;

    @Mark(30)
    int single;

    int none;

    @Marks({})
    int empty;

    @Other(7)
    int otherOnly;

    @Mark(10)
    @Mark(20)
    public AnnotationsByTypeFixtures() {
    }

    @Mark(30)
    public AnnotationsByTypeFixtures(String value) {
    }

    public AnnotationsByTypeFixtures(int value) {
    }

    @Marks({})
    public AnnotationsByTypeFixtures(boolean value) {
    }

    @Mark(10)
    @Mark(20)
    public void repeated() {
    }

    @Mark(30)
    public void single() {
    }

    public void none() {
    }

    @Marks({})
    public void empty() {
    }

    @Other(7)
    public void otherOnly() {
    }
}