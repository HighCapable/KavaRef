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
 * This file is created by fankes on 2026/12/3.
 */
package com.highcapable.kavaref.demo;

/**
 * Annotation sets and generic exceptions expose wildcard matching boundaries.
 */
@SuppressWarnings("ALL")
public class VagueTypeFixtures {

    @AnnotationConditionFixtures.First
    @AnnotationConditionFixtures.Second
    int both;

    @AnnotationConditionFixtures.First
    int firstOnly;

    int none;

    @AnnotationConditionFixtures.First
    @AnnotationConditionFixtures.Second
    VagueTypeFixtures() {
    }

    @AnnotationConditionFixtures.First
    VagueTypeFixtures(String value) {
    }

    VagueTypeFixtures(String value, int marker) {
    }

    void receiver(@AnnotationConditionFixtures.FirstType @AnnotationConditionFixtures.SecondType VagueTypeFixtures this) {
    }

    void groups(@AnnotationConditionFixtures.FirstType @AnnotationConditionFixtures.SecondType String first,
                String middle, @AnnotationConditionFixtures.SecondType String last)
            throws @AnnotationConditionFixtures.FirstType @AnnotationConditionFixtures.SecondType IllegalArgumentException,
            @AnnotationConditionFixtures.SecondType IllegalStateException {
    }

    <E extends Exception> void genericException() throws E {
    }

    void plainException() throws Exception {
    }

    void pairExceptions() throws Exception, IllegalArgumentException {
    }
}