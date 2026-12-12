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
package com.highcapable.kavaref.demo.android;

import java.io.Serializable;
import java.util.List;

@SuppressWarnings("ALL")
public class TypeMatcherFixtures<
        T,
        U extends Number,
        V extends Number & Comparable<V>,
        D extends Comparable<D> & Serializable,
        E extends Serializable & Comparable<E>,
        R extends Comparable<R>> {

    public Outer<String>.Inner<Integer> ownerString;
    public Outer<Long>.Inner<Integer> ownerLong;
    public Outer<String>.Inner<Long> ownerOtherArgument;
    public Outer.Inner rawInner;
    public Outer<String>.Inner<Integer>.Leaf<Double> nestedOwnerString;
    public Outer<Long>.Inner<Integer>.Leaf<Double> nestedOwnerLong;
    public Outer<String>.Inner<Long>.Leaf<Double> nestedOwnerOtherArgument;

    public T classVariable;
    public U numberVariable;
    public V multipleVariable;
    public D comparableFirstVariable;
    public E serializableFirstVariable;
    public R recursiveVariable;
    public T[] classVariableArray;
    public U[] numberVariableArray;

    public String text;
    public List<String> stringList;
    public List<Integer> integerList;
    public List<? extends Number> upperList;
    public List<? super Number> lowerList;
    public List<?> anyList;
    public List rawList;
    public List<String>[] stringListArray;
    public List<Integer>[] integerListArray;
    public String[] stringArray;
    public List<List<String>> nestedStringList;
    public List<List<Integer>> nestedIntegerList;

    public <T> TypeMatcherFixtures(T value) {
    }

    public <T> TypeMatcherFixtures(T value, int marker) {
    }

    public <T> T variable(T value) {
        return value;
    }

    public <T> T variable(T value, int marker) {
        return value;
    }

    public static class OtherVariables<T> {

        public T value;
    }

    public static class Outer<A> {

        public class Inner<B> {

            public class Leaf<C> {
            }
        }
    }
}