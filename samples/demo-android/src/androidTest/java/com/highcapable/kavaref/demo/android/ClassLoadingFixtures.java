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
public class ClassLoadingFixtures {

    public static class InitFlags {
        public static boolean toClassDefaultInitialized = false;
        public static boolean toClassExplicitInitialized = false;
        public static boolean variousClassInitialized = false;
        public static boolean fallbackInitialized = false;
        public static boolean lazyFallbackInitialized = false;
    }

    public static class ToClassDefaultTarget {
        static {
            InitFlags.toClassDefaultInitialized = true;
        }
    }

    public static class ToClassExplicitTarget {
        static {
            InitFlags.toClassExplicitInitialized = true;
        }
    }

    public static class VariousClassTarget {
        static {
            InitFlags.variousClassInitialized = true;
        }
    }

    public static class FailingLoadTarget {
        static {
            if (true) throw new IllegalStateException("load initialization failed");
        }
    }

    public static class FailingFallbackTarget {
        static {
            if (true) throw new IllegalStateException("fallback initialization failed");
        }
    }

    public static class FailingLazyTarget {
        static {
            if (true) throw new IllegalStateException("lazy initialization failed");
        }
    }

    public static class FailingLazyFallbackTarget {
        static {
            if (true) throw new IllegalStateException("lazy fallback initialization failed");
        }
    }

    public static class FallbackTarget {
        static {
            InitFlags.fallbackInitialized = true;
        }
    }

    public static class LazyFallbackTarget {
        static {
            InitFlags.lazyFallbackInitialized = true;
        }
    }
}
