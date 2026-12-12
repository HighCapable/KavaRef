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

import java.util.List;

@SuppressWarnings("ALL")
public class TypeConditionFixtures {

    public void plain(String value) {
    }

    public void named(String first, String second) {
    }

    public void mixed(Object first, String second) {
    }

    public void exceptions() throws IllegalArgumentException, IllegalStateException {
    }

    public void unbounded(List<?> list) {
    }

    public void upperBounded(List<? extends Number> list) {
    }

    public void lowerBounded(List<? super Number> list) {
    }

    public <A extends Number> void singleNumberTypeParam() {
    }

    public <A extends Number, B extends Number> void pairNumberTypeParams() {
    }

    public <A extends Number, B extends CharSequence> void mixedTypeParams() {
    }

    public static class LoaderToken {
    }

    public LoaderToken loaderToken(LoaderToken value) {
        return value;
    }

    public LoaderToken[][] loaderArrays(LoaderToken[][] values) {
        return values;
    }

    public int[][] primitiveArrays(int[][] values) {
        return values;
    }

    public static class ExecutableTarget {

        public ExecutableTarget() {
        }

        @AnnotationConditionFixtures.First
        public <T extends Number, E extends Exception> ExecutableTarget(
                List<? super T> numbers, @AnnotationConditionFixtures.Second String... values) throws E, IllegalStateException {
        }

        @AnnotationConditionFixtures.First
        public <T extends Number, E extends Exception> void genericVarargs(
                List<? super T> numbers, @AnnotationConditionFixtures.Second String... values) throws E, IllegalStateException {
        }

        public void plain() {
        }
    }
}