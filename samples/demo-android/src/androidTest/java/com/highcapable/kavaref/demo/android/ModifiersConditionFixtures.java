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

@SuppressWarnings("ALL")
public class ModifiersConditionFixtures {

    public void varargs(String... args) {
    }

    public static class Base<T> {
        public T get() {
            return null;
        }
    }

    public static class Sub extends Base<String> {
        @Override
        public String get() {
            return "sub";
        }
    }

    public static final int CONSTANT = 1;
    public volatile int changing;
    public transient int temporary;

    public synchronized void synchronizedValue() {
    }

    public native void nativeValue();

    public static final void fixedValue() {
    }

    public abstract static class AbstractTarget {
        protected abstract void abstractValue();
    }
}
