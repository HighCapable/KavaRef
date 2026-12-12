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

import com.highcapable.kavaref.condition.FieldCondition;
import com.highcapable.kavaref.condition.base.MemberCondition;

@SuppressWarnings("ALL")
public class ConditionReuseFixtures {

    public static class JavaConditions {

        public static FieldCondition<ResolverFixtures> copiedNumberCondition(MemberCondition.Configuration<ResolverFixtures> configuration) {
            FieldCondition<ResolverFixtures> condition = new FieldCondition<ResolverFixtures>().name("number");
            condition.build(configuration);
            return condition.copy();
        }
    }

    public static String staticValue() {
        return "static";
    }

    public String instanceValue() {
        return "instance";
    }

    public void throwing() throws Exception {
    }
}