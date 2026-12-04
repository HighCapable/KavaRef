# kavaref-core

![Maven Central](https://img.shields.io/maven-central/v/com.highcapable.kavaref/kavaref-core?logo=apachemaven&logoColor=orange&style=flat-square)
<span style="margin-left: 5px"/>
![Maven metadata URL](https://img.shields.io/maven-metadata/v?metadataUrl=https%3A%2F%2Fraw.githubusercontent.com%2FHighCapable%2Fmaven-repository%2Frefs%2Fheads%2Fmain%2Frepository%2Freleases%2Fcom%2Fhighcapable%2Fkavaref%2Fkavaref-core%2Fmaven-metadata.xml&logo=apachemaven&logoColor=orange&label=highcapable-maven-releases&style=flat-square)

This is the core dependency of KavaRef, and you need to introduce this module to use the basic features of KavaRef.

## Configure Dependency

You can add this module to your project using the following method.

We recommend that you first refer to [kavaref-bom](./kavaref-bom.md) to use BOM for unified version management.

### Version Catalog (Recommended)

Add dependency in your project's `gradle/libs.versions.toml`.

```toml
[versions]
kavaref-core = "<version>"

[libraries]
kavaref-core = { module = "com.highcapable.kavaref:kavaref-core", version.ref = "kavaref-core" }
```

Configure dependency in your project's `build.gradle.kts`.

```kotlin
implementation(libs.kavaref.core)
```

Please change `<version>` to the version displayed at the top of this document.

### Traditional Method

Configure dependency in your project's `build.gradle.kts`.

```kotlin
implementation("com.highcapable.kavaref:kavaref-core:<version>")
```

Please change `<version>` to the version displayed at the top of this document.

::: danger

Since `1.1.0`, in order to be compatible with the differences in binary files distributed for each platform,
KavaRef introduced a new base module. When updating to this version,
you must choose a platform-related base module as a dependency, otherwise it will cause a `NoClassDefFoundError` exception.

For the Android platform, please choose [kavaref-android](kavaref-android.md), and for the JVM platform, please choose [kavaref-jvm](kavaref-jvm.md).

:::

## Function Introduction

You can view the KDoc [click here](kdoc://kavaref-core).

### Basic Usage

KavaRef adopts a chained call design, which creates extension methods for available Java reflection APIs (such as `Class`).
You only need to call `resolve()` to these contents to enter the world of KavaRef.

The relationship diagram is as follows.

``` :no-line-numbers
KavaRef
└── KClass/Class.resolve()
    ├── method()
    ├── constructor()
    └── field()
```

Next, we will give multiple examples of Java `Class`, which will be explained based on them in the future.

```java :no-line-numbers
package com.demo;

public class BaseTest {

    public BaseTest() {
        // ...
    }

    private void doBaseTask(String taskName) {
        // ...
    }
}
```

```java :no-line-numbers
package com.demo;

public class Test extends BaseTest {

    private Test() {
        // ...
    }

    private static TAG = "Test";

    private boolean isTaskRunning = false;

    private void doTask(String taskName) {
        // ...
    }

    private void release(String taskName, Function<boolean, String> task, boolean isFinish) {
        // ...
    }

    private void stop() {
        // ...
    }

    private String getName() {
        // ...
    }
}
```

```java :no-line-numbers
import java.util.List;

public class Box<T> {

    public void print(T item, String str) {
        // ...
    }

    public void printAll(List<String> items) {
        // ...
    }
}
```

Suppose we want to get the `doTask` method of `Test` and execute it. In KavaRef, you can do it in the following way.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Reflect it by instantiating Class.
// In KavaRef you don't need to convert it to `java.lang.Class`,
// it will automatically call KClass.java.
Test::class
    // Create KavaRef reflections.
    .resolve()
    // Create method condition.
    .method {
        // Set method name.
        name = "doTask"
        // Set method parameter type.
        parameters(String::class)
    }
    // After the condition is executed, the matching List<MethodResolver>
    // instance will be returned.
    // Here we get the first filtering result.
    .first()
    // Set an instance of Test on MethodResolver.
    .of(test)
    // Call the method and pass in parameters.
    .invoke("task_name")
```

In the above writing method, we use `Test::class.resolve()` to get the KavaRef reflection instance of the current `Class`.
Then create a method filtering condition `MethodCondition` using `method { ... }`, which sets the method name and parameter type, and returns the `List<MethodResolver>` instance after execution.
Then we use `first()` to get the first matched `MethodResolver` instance,
then use `of(test)` to set the current instance of `Class`, and finally use `invoke("task_name")` to execute the method and pass in the parameters.

In this, MethodCondition is inherited from MemberCondition, which allows you to conditionally filter the Method, containing a conditional image of the Java-core reflection API.
You can view the corresponding comments to understand the native usage of each API.

Similarly, MethodResolver is inherited from `MemberResolver`, which allows you to make reflection calls to `Method` in the filtered result.

Since the reflection requirement here is to obtain an available method result, the call chain of `method { ... }.first()` may be more cumbersome,
so there is the following simplified solution.

> The following example

```kotlin
Test::class
    .resolve()
    // Use firstMethod directly to get the first matching
    // MethodResolver instance.
    .firstMethod {
        name = "doTask"
        parameters(String::class)
    }
    .of(test)
    .invoke("task_name")
```

Since we can now get an instance of `Test`, there is also a simplified way to write this:
you can use this instance to create KavaRef reflections directly.

> The following example

```kotlin
// Here, the test instance test will be passed to
// KavaRef and get test::class.java.
test.asResolver()
    .firstMethod {
        name = "doTask"
        parameters(String::class)
    } // Since you set up an instance, of(test) is no longer needed here.
    .invoke("task_name")
```

::: danger

`asResolver()` always uses the caller as the instance, it cannot be used on `Class` or `KClass`,
calling it directly on `Class` or `KClass` will cause a compilation error, please use `resolve()` to reflect the members of a class.

If the type of the caller is declared as `Any` or other types but it is actually a `Class` or `KClass` object,
it will also be used as the instance, and the members of `Class` or `KClass` itself will be reflected at this time.

:::

Next, we need to get the `isTaskRunning` variable, which can be written in the following form.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Call and execute with KavaRef.
val isTaskRunning = test.asResolver()
    .firstField {
        name = "isTaskRunning"
        type = Boolean::class
    }.get<Boolean>()
```

The constructor in `Test` is private, and now we can create an instance of it using the following method.

> The following example

```kotlin
val test = Test::class.resolve()
    .firstConstructor {
        // For the zero parameter constructor,
        // the following condition can be used to filter.
        // It is equivalent to parameterCount = 0.
        // Do not write it as parameters(), it adds no condition without parameter types.
        emptyParameters()
    }.create() // Create a new Test instance.
```

You can also use `createAsType<T>()` to specify its superclass type `BaseTest` for the actual object `Test`.

> The following example

```kotlin
val test = Test::class.resolve()
    .firstConstructor {
        emptyParameters()
    }.createAsType<BaseTest>() // Create a new BaseTest instance.
```

::: tip

In addition to methods such as `firstMethod`, you can also use methods such as `lastMethod` to get the last matching `MethodResolver` instance, which is equivalent to `method { ... }.last()`.

After you get the `MemberResolver` instance, you can use `self` to get the `Member` original instance of the current `MemberResolver` to do some of your own operations.

In `MemberResolver` inherited from `InstanceAwareResolver` (for example `MethodResolver` and `FieldResolver`), you can use `of(instance)`
to set the current instance. If the reflection is a static member, you do not need to set the instance.

:::

::: warning

Typed functions such as `get<T>()` and `invoke<T>()` do not check the actual type, a `ClassCastException` will be thrown when using the result if the type does not match.

The `Any.resolve()` function has been deprecated in version `1.0.1` and removed in version `1.0.2`,
because it pollutes the namespace (for example `File.resolve("/path/to/file")`), and now use `Any.asResolver()` instead.

:::

::: danger

In `MemberResolver` inherited from `InstanceAwareResolver`, the type of `of(instance)` requires the same type as the currently reflected `Class` instance generic type.
Unless the `Class` generic type is not specified, or the `Class` generic type is set to `Any`.

If `of(instance)` shows a `Required: Nothing?` error (this is usually due to `Class` created via `Class.forName(...)` or `ClassLoader.loadClass(...)`),
then your `Class` is `Class<*>` (in Java it is `Class<?>`).
At this time, if you do not want to specify the type, please set or convert it to `Class<Any>`, as follows.

> The following example

```kotlin
val myClass = Class.forName("com.xxx.MyClass") as Class<Any>
// Suppose this is an instance of this Class.
val myClassInstance: Any
myClass.resolve()
    .firstMethod {
        // ...
    }.of(myClassInstance).invoke(...)
```

You can also use [Create Class Object](kavaref-extension.md#create-class-object) provided in [kavaref-extension](kavaref-extension.md) to solve this problem.

:::

### Freedom Conditions

In `MemberCondition`, `name`, `type`, `parameterCount` and other conditions can all use the Kotlin DSL feature to create free filtering conditions.

Suppose we want to get the `doTask` method in `Test`, we can use the following implementation.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Call and execute with KavaRef.
Test::class.resolve()
    .firstMethod {
        // Use lambda to set the method name.
        name {
            // Set the name not case sensitive.
            it.equals("dotask", ignoreCase = true)
        }
        // Set parameter type.
        parameters(String::class)
    }.of(test).invoke("task_name")
```

In addition to the basic conditions mentioned above, you can also write lambda filtering conditions for complex information such as annotations, exceptions, and generics:

- `annotations`: Through the lambda overload, you can directly perform custom matching on the annotation instances declared on the member (method, constructor, or field). The parameter passed in is `List<Annotation>` (keeping the original declaration structure, repeatable annotations are passed in as containers). Since `annotations(Task::class)` requires that the annotations declared on the member exactly match the specified list, if you only need to match whether it contains `@Task(name = "sync")`, you can use the lambda overload:
- Match members containing the target annotation: `annotations { it.any { a -> a is Task && a.name == "sync" } }`
- Exclude members containing the target annotation: `annotations { it.none { a -> a is Task && a.name == "sync" } }`

Methods and constructors also support the following lambda condition overloads:

- `exceptionTypes`: Receives the list of declared exceptions (`List<Class<*>>`). For example, `exceptionTypes { it.isEmpty() }` matches members with no declared exceptions.
- `parameterAnnotations`: Receives a two-dimensional list of annotations arranged in parameter order (`List<List<Annotation>>`), with each parameter position occupying one item (empty list if no annotations). For example, `parameterAnnotations { it.getOrNull(1)?.isNotEmpty() == true }` matches members whose second parameter has annotations.
- `genericParameters` / `genericExceptionTypes`: Receives `List<Type>`, corresponding to generic parameter types and generic exception types respectively.
- `typeParameters`: Receives the type variables declared by the member itself (`List<TypeVariable<*>>`). For example, `typeParameters { it.any { v -> v.name == "T" } }` matches members that declare the type parameter `T`.

::: tip

All conditions are filtered in a fixed order inside KavaRef instead of the order you write them,
once a member is excluded by a condition, the subsequent conditions will no longer be evaluated for it.

If a freedom condition throws an exception while filtering a member, the member will be treated as not matched,
so you can write freedom conditions only for the members you care about.

If no member is found in the end, these exceptions will be listed in the exception message of no member found,
please refer to [Exception Handling](#exception-handling) for details.

:::

### Generic Conditions

KavaRef supports adding generic filtering conditions, which you can use the relevant functions provided by `TypeMatcher`.

Suppose we need to filter the `print` method in `Box<String>`.

> The following example

```kotlin
// Suppose this is an example of this Class.
val box: Box<String>
// Call and execute with KavaRef.
box.asResolver()
    .firstMethod {
        name = "print"
        // Set generic parameter conditions.
        genericParameters(
            // Filter generic name "T".
            typeVar("T"),
            // Create TypeMatcher through Class.
            String::class.toTypeMatcher()
        )
    }.invoke("item", "str")
```

If you need to filter the `printAll` method in `Box`, you can use `parameterizedBy(...)` to match its `List<String>` parameter.

> The following example

```kotlin
// Suppose this is an example of this Class.
val box: Box<String>
// Call and execute with KavaRef.
box.asResolver()
    .firstMethod {
        name = "printAll"
        // Match List<String> parameter.
        genericParameters(List::class.parameterizedBy(String::class.toTypeMatcher()))
    }.invoke(listOf("item"))
```

::: tip

`TypeMatcher` is a functional interface, so you can also use a lambda to create a custom match.

`Class.toTypeMatcher()` only matches the same `Class`, and `Type.toTypeMatcher()` creates an `ExactTypeMatcher` that performs an exact match by the native `Type` equality,
without erasing generic arguments or normalizing wildcards.

`typeVar` can specify the name `name`, upper bounds `bounds` and declarer `declaration` respectively.
The specified conditions must all be satisfied, and they are unlimited when not specified. `bounds` matches by count and position,
and a type variable without an explicit upper bound still has the `Object` upper bound, which is not equal to an empty bounds list.

`parameterizedBy(...)` does not check the external type (owner) by default.
You can add a check with `withOwner(matcher)`, and `withOwner(null)` requires no external type.

:::

### Vague Conditions

You will notice that there is a `release` method in `Test`, but its method parameters are very long and some types may not be directly obtainable.

At this point, you can use the `parameters(...)` condition with `VagueType` to fill in the method parameter types you don't want to specify.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Call and execute with KavaRef.
Test::class.resolve()
    .firstMethod {
        name = "release"
        // Use VagueType to fill in the types you don't want to specify,
        // while ensuring that other types can match.
        parameters(String::class, VagueType, Boolean::class)
    } // Get this method.
```

`VagueType` is also a `TypeMatcher`, so you can use it directly in generic conditions such as `genericParameters`, `genericExceptionTypes`,
or nested in `parameterizedBy(...)`, where one placeholder matches one type and the length of the list remains unchanged.

> The following example

```kotlin
// Suppose this is an example of this Class.
val box: Box<String>
// Call and execute with KavaRef.
box.asResolver()
    .firstMethod {
        name = "printAll"
        // Use VagueType to fill in any type in List<String>.
        genericParameters(List::class.parameterizedBy(VagueType))
    }.invoke(listOf("item"))
```

In `annotations(...)`, `VagueType` means "the specified annotation types must exist, and other annotations are optional (including none)".
For example, `annotations(Task::class, VagueType)` matches any member that declares `@Task`,
and grouped annotation conditions (`parameterAnnotations`) still match strictly by count and position.

::: tip

You can create it using `VagueType`, `VagueType::class` or `VagueType::class.java`, all of which are correctly recognized as vague filtering conditions.

In generic conditions, use the `VagueType` object itself. `VagueType::class` and `VagueType::class.java` are `Class` forms, which only apply to `Class`-based conditions such as `parameters` and `annotations`.

:::

::: warning

Non-generic single-value conditions `type` and `returnType` do not support `VagueType`.

:::

### Filter in Superclass

You will notice that `Test` inherits from `BaseTest`, and now we want to get the `doBaseTask` method of `BaseTest`.

Without knowing the superclass name, we only need to add `superclass()` to the filter condition to achieve this function.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Call and execute with KavaRef.
Test::class.resolve()
    .firstMethod {
        name = "doBaseTask"
        parameters(String::class)
        // Just add this condition.
        superclass()
    }.of(test).invoke("task_name")
```

At this time, we can get this method in the superclass.

::: tip

`superclass()` once set it,it will automatically loop backwards whether there is this method in all inherited
superclasses until `java.lang.Object` (including `java.lang.Object` itself).

`superclass()` only takes effect on the current filter condition,
other filter conditions created in the same `resolve()` will not be affected.

You can use the `filter` parameter of `superclass` to choose which classes to search for members.
The filter starts with the current `Class`.
Returning `true` searches that class for members; returning `false` skips it and continues with the next class.

:::

::: danger

The current filtering method can only filter to the current `Class` method unless the `superclass()` condition is specified,
which is the default behavior of the Java reflection API.
KavaRef will call `Class.getDeclaredMethods()` to get the current `Class` method instead of `Class.getMethods()`.

:::

If you also need to filter the members in interfaces, such as default methods in interfaces, you can use `superclass(interfaces = true)`.

> The following example

```kotlin
// Suppose this is an instance of this Class,
// it implements the interface that declares the doApiTask method.
val test: Test
// Call and execute with KavaRef.
Test::class.resolve()
    .firstMethod {
        name = "doApiTask"
        // Filter in superclasses and interfaces.
        superclass(interfaces = true)
    }.of(test).invoke()
```

::: tip

`superclass(interfaces = true)` will filter all superclasses in the way of `superclass()` first, then filter all interfaces,
a sub-interface is always filtered before its super-interfaces.

Default methods, static methods and constants in interfaces can all be filtered.

If the example above's `Test` itself also declares `doApiTask`, but you only want the method declared in an interface, use `superclass(interfaces = true) { it.isInterface }`.

:::

::: warning

On Android, if the minSdk of the app is lower than 24, D8 will move the static methods in interfaces to its generated helper classes at compile time,
and these static methods cannot be filtered in interfaces at this time.

:::

### Other Conditions

KavaRef provides some filtering conditions to assist in the use of the Java reflection API.

Suppose we want to get the contents of the static variable `TAG` in `Test`.

In order to reflect that the filtering conditions include static descriptors, we can implement them using the following methods.

> The following example

```kotlin
val tag = Test::class.resolve()
    .firstField {
        name = "TAG"
        type = String::class
        // Create descriptor filtering.
        modifiers(Modifiers.STATIC)
        // Or.
        modifiers {
            it.contains(Modifiers.STATIC)
        }
    }.get<String>() // Get field content.
```

You can also use string types to pass in full class names in conditions such as `type`, `parameters`, etc.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Call and execute with KavaRef.
Test::class.resolve()
    .firstMethod {
        name = "doTask"
        // Pass the full class name using string type.
        parameters("java.lang.String")
    }.of(test).invoke("task_name")
```

::: tip

When resolving a class name from a string, KavaRef prefers the `ClassLoader` of the reflected `Class` first.
If a `ClassNotFoundException` is thrown, it then tries `ClassLoaderProvider.classLoader` and the `ClassLoader` that loaded KavaRef in turn.
It only continues to the next `ClassLoader` when a `ClassNotFoundException` is thrown.

This differs from manually calling `String.toClass` with a `ClassLoader`, which only uses the one you specify.

:::

### Exception Handling

By default, KavaRef throws an exception when a member is not found during a reflection call.

> The following example

```kotlin
Test::class.resolve()
    .method {
        name = "doNonExistentMethod"
    } // NoSuchMethodException will be thrown here.
```

If you do not want an exception to be thrown, you can set the optional condition `optional()`.

> The following example

```kotlin
Test::class.resolve()
    // Set optional conditions.
    .optional()
    .method {
        name = "doNonExistentMethod"
        
    } // Return empty List<MethodResolver>.
```

KavaRef prints the complete exception content for debugging, and when using `optional()`, the exception is printed as a WARN level log.

> The following example

``` :no-line-numbers
No method found matching the condition for the current class.
class com.demo
  name: doNonExistentMethod
  parameters: [class java.lang.String, boolean]
```

If the [Freedom Conditions](#freedom-conditions) throw exceptions during filtering, these conditions will be marked with `[!]` in the table,
and the members that threw exceptions and their complete exception stack traces will be listed below by condition name.

If all members have been excluded by other conditions before reaching a freedom condition,
this freedom condition will not be evaluated in this filtering, and it will be marked with `[-]` in the table.

> The following example

```kotlin
Test::class.resolve()
    .method {
        // For methods whose return type is not an array, componentType is null,
        // so a NullPointerException will be thrown here.
        returnType { it.componentType.name == "java.lang.String" }
        // All methods have been excluded by the condition above, so this condition will not be evaluated.
        genericReturnType { it is ParameterizedType }
    } // NoSuchMethodException will be thrown here.
```

The printed exception content is as follows.

> The following example

``` :no-line-numbers
No method found matching the condition for the current class.
class com.demo
  returnTypeCondition: [!] (Runtime Condition)
  genericReturnTypeCondition: [-] (Runtime Condition)

Suggestion: ...
[!] Exceptions thrown by runtime conditions:
[returnTypeCondition]
- public void com.demo.doTask(java.lang.String)
java.lang.NullPointerException: ...
    at ...
```

When using `optional()`, the WARN level log will also contain these contents.

If you don't want KavaRef to throw or print anything, you can use `optional(silent = true)` to silently handle it,
but we **do not recommend this**, which will mask the problem unless it is necessary.

::: danger

If you set `optional()`, please do not use `firstMethod`, `firstConstructor` and other methods to get a single result.
Because they throw an exception with empty list when there is no result, you can use the method with the suffix `OrNull` to get a single result.

But one thing you need to pay attention to here is that if you do not set `optional()`,
then methods such as `firstMethodOrNull` will still throw exceptions when there is no result**, which is the expected behavior because `method { ... }`
This is the "build" operation of the filter. Exceptions are handled here.
Methods such as `firstMethodOrNull` are just an encapsulation.
It is an exception handling of Kotlin's own standard library whether the result `List` is empty. It does not participate in exception handling of KavaRef filters.

So you must do it like the following.

> The following example

```kotlin
Test::class.resolve()
    // Set optional conditions.
    .optional()
    .firstMethodOrNull {
        name = "doNonExistentMethod"
    } // Return MethodResolver or null.
```

:::

### Log Management

KavaRef provides its own log management function, you can set the minimum log level through `KavaRef.logLevel`.

You can set `KavaRef.logLevel = KavaRefRuntime.LogLevel.DEBUG` to enable DEBUG level logs so that KavaRef
prints more detailed step-by-step filtering condition logs to the console during the filtering process.

If you want to turn off all log printing of KavaRef, you can set `KavaRef.logLevel = KavaRefRuntime.LogLevel.OFF`.

::: tip

On the JVM platform, KavaRef prints logs to the standard error output (`System.err`) by default, you don't need to introduce any logging framework.

On the Android platform, KavaRef uses `android.util.Log` as an implementation of log printing, and you don't need additional configuration.

On any platform, the log level of KavaRef is only controlled by `KavaRef.logLevel`.

:::

If you have more advanced requirements, you can implement `KavaRefRuntime.Logger` to customize your own log printing method.

> The following example

```kotlin
class MyLogger : KavaRefRuntime.Logger {

    // Here you can specify the tag for log printing.
    override val tag = "MyLogger"

    override fun debug(msg: Any?, throwable: Throwable?) {
        // Implement your log printing logic here.
    }

    override fun info(msg: Any?, throwable: Throwable?) {
        // Implement your log printing logic here.
    }

    override fun warn(msg: Any?, throwable: Throwable?) {
        // Implement your log printing logic here.
    }

    override fun error(msg: Any?, throwable: Throwable?) {
        // Implement your log printing logic here.
    }
}
```

Then, set it to KavaRef.

> The following example

```kotlin
KavaRef.setLogger(MyLogger())
```

If you need to integrate KavaRef logs into third-party logging frameworks such as SLF4J,
you can find the corresponding integration methods in [here](../config/runtime-loggers.md).

### Advanced Usage

The above content explains all the usage methods in standard scenarios.
If you have a more fine-grained usage scenario, you can manually create related components of KavaRef.

If you don't like the Kotlin lambda writing, you can create chained calls manually.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Call and execute with KavaRef.
Test::class.resolve()
    .method() // Conditions begin.
    .name("doTask")
    .parameters(String::class)
    .build() // Conditions ends (executes)
    .first()
    .of(test) // Setting up instance.
    .invoke("task_name")
```

You can also manually create any filtering conditions to achieve multiplexing it in any reflection.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Create MethodCondition manually.
val condition = MethodCondition<Test>()
condition.name = "doTask"
condition.parameters(String::class)
// Apply condition to reflection object.
Test::class.resolve()
    .firstMethod(condition)
    .of(test) // Setting up instance.
    .invoke("task_name")
```

Alternatively, you can also manually and completely implement the entire reflection process.

> The following example

```kotlin
// Suppose this is an example of this Class.
val test: Test
// Create MethodCondition manually.
val condition = MethodCondition<Test>()
condition.name = "doTask"
condition.parameters(String::class)
// Create MemberCondition.Configuration manually.
val configuration = Test::class.java.createConfiguration(
    memberInstance = test, // Setting up instance.
    processorResolver = null, // Use the default resolver, refer to the "Custom Resolver" below.
    // Whether to filter in superclass, applies to all conditions using this configuration.
    // NO means not to filter, NORMAL is the same as superclass(),
    // INCLUDE_INTERFACES is the same as superclass(interfaces = true).
    superclass = MemberCondition.Configuration.Superclass.NO,
    optional = MemberCondition.Configuration.Optional.NO // Configure optional conditions.
)
// Create and start filtering.
val resolvers = condition.build(configuration)
// Get the first result.
val resolver = resolvers.first()
// Execute the method.
resolver.invoke("task_name")
```

If you have more advanced requirements for business layer logic, you can also use `mergeWith` to merge multiple filter conditions.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Create MethodCondition manually.
// Create the first condition.
val condition1 = MethodCondition<Test>()
condition1.name = "doTask"
// Create a second condition.
val condition2 = MethodCondition<Test>()
condition2.parameters(String::class)
// Merge condition2 into condition1.
// At this time, the condition of condition1 will contain the condition that condition2 is not null.
// The duplicated conditions in condition1 will be overwritten by the condition2 condition.
condition1.mergeWith(condition2)
// You can also use the infix syntax.
condition1 mergeWith condition2
// Call and execute with KavaRef.
Test::class.resolve()
    .firstMethod(condition1)
    .of(test)
    .invoke("task_name")
```

::: danger

Once a `MemberCondition` has a `MemberCondition.Configuration`, you can still call `build()` repeatedly to look up members, but you cannot reconfigure it through `build(...)`.
To use a different configuration, call `copy()` to create a new `MemberCondition`.

Similarly, `InstanceAwareResolver` is not allowed to duplicately set up new instances after setting the instance via `MemberCondition.Configuration.memberInstance` or `of(instance)`.
At this time, you also need to use `copy()` to copy and create a new `InstanceAwareResolver`.

:::

### Using Existing Members

If you already have a `Method`, `Field` or `Constructor` from Java reflection or another source, you can use `createResolver()` to create the corresponding `MemberResolver`.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Read and write a field using an existing Field.
val field = Test::class.java.getDeclaredField("isTaskRunning")
val fieldResolver = field.createResolver().of(test)
fieldResolver.set(true)
val isTaskRunning = fieldResolver.get<Boolean>()
// Invoke a method using an existing Method.
val method = Test::class.java.getDeclaredMethod("doTask", String::class.java)
method.createResolver().of(test).invoke("task_name")
// Create an instance using an existing Constructor.
val constructor = Test::class.java.getDeclaredConstructor()
val instance = constructor.createResolver().create()
```

### Custom Resolver

KavaRef uses the default `Member` resolver for filtering.
If you want to implement your own resolver, you can customize the global and the resolver used for each reflection process.

You can inherit from `MemberProccessor.Resolver` to implement your own resolver.

> The following example

```kotlin
class MyMemberProcessorResolver : MemberProcessor.Resolver() {

    override fun <T : Any> getDeclaredConstructors(declaringClass: Class<T>): List<Constructor<T>> {
        // Intercept and implement your constructor filtering logic here.
        return super.getDeclaredConstructors(declaringClass)
    }

    override fun <T : Any> getDeclaredMethods(declaringClass: Class<T>): List<Method> {
        // Intercept and implement your method filtering logic here.
        return super.getDeclaredMethods(declaringClass)
    }

    override fun <T : Any> getDeclaredFields(declaringClass: Class<T>): List<Field> {
        // Intercept and implement your field filtering logic here.
        return super.getDeclaredFields(declaringClass)
    }
}
```

You can then set it to the global configuration.

> The following example

```kotlin
MemberProcessor.globalResolver = MyMemberProcessorResolver()
```

Alternatively, during each reflection, you can set up a custom resolver using `MemberCondition.Configuration` or use a chain call to set up a resolver.

> The following example

```kotlin
// Create resolver.
val myResolver = MyMemberProcessorResolver()
// Suppose this is an instance of this Class.
val test: Test
// Call and execute using KavaRef.
Test::class.resolve()
    // Set custom resolver.
    .processor(myResolver)
    .firstMethod {
        name = "doTask"
        parameters(String::class)
    }.of(test).invoke("task_name")
```

::: tip

You can find some publicly maintained custom solvers in [here](../config/processor-resolvers.md) and define them in your project to use.

:::

### Custom Handler

KavaRef uses the default `Member` handler for invocation and read/write operations.
If you want to implement your own handler, you can customize the handler used by each `MemberResolver`.

You can inherit from `MethodResolver.Handler`, `ConstructorResolver.Handler` or `FieldResolver.Handler` to implement your own handler.

> The following example

```kotlin
class MyMethodHandler : MethodResolver.Handler() {

    override fun invoke(method: Method, instance: Any?, args: Array<out Any?>): Any? {
        // Intercept and implement your method invocation logic here.
        return super.invoke(method, instance, args)
    }
}

class MyFieldHandler : FieldResolver.Handler() {

    override fun get(field: Field, instance: Any?): Any? {
        // Intercept and implement your field reading logic here.
        return super.get(field, instance)
    }

    override fun set(field: Field, instance: Any?, value: Any?) {
        // Intercept and implement your field writing logic here.
        super.set(field, instance, value)
    }
}

class MyConstructorHandler : ConstructorResolver.Handler() {

    override fun <T> newInstance(constructor: Constructor<T>, args: Array<out Any?>): T {
        // Intercept and implement your instance creation logic here.
        return super.newInstance(constructor, args)
    }
}
```

The handler calls `requireAccessible(member)` to make the member accessible before performing the operation,
if you don't need this step, you can override it without calling `super`.

> The following example

```kotlin
class MyMethodHandler : MethodResolver.Handler() {

    override fun requireAccessible(member: Method) {
        // Skip making the member accessible by not calling super.
    }
}
```

You can then use `withHandler(handler)` to set the handler.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Call and execute using KavaRef.
Test::class.resolve()
    .firstMethod {
        name = "doTask"
        parameters(String::class)
    }.of(test)
    // Set custom handler.
    .withHandler(MyMethodHandler())
    .invoke("task_name")
```

::: warning

`withHandler(handler)` does not modify the current `MemberResolver`, please use the `MemberResolver` it returns for subsequent operations.

:::

::: tip

You can find some publicly maintained custom handlers in [here](../config/resolver-handlers.md) and define them in your project to use.

:::

### About Cache

Due to the diversity of filtering conditions, KavaRef does not directly provide caching function,
and the implementation method of caching will also vary depending on the implementation method of each developer.

We recommend manually implementing caches of `MemberResolver` created with filter results for improved performance
and refer to [Advanced Usage](#advanced-usage) to split filter conditions to optimize code reuse.

::: danger

If you use `val myResolver by lazy { ... }` to implement the cache, for example, do so below.

> The following example

```kotlin
val myResolver by lazy {
    Test::class.resolve()
        .firstMethod {
            name = "doTask"
            parameters(String::class)
        }
}
```

You may do this when calling.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Call and execute using KavaRef.
myResolver.of(test).invoke("task_name")
```

Please note that since `MemberResolver` is cached, the same instance is called every time you reference it,
and the instance object of `MemberResolver` is not allowed to be set duplicately (see the "Pay Attention" below [Advanced Usage](#advanced-usage)).

So calling this directly will throw an exception, you need to change it to the following form.

> The following example

```kotlin
// Suppose this is an instance of this Class.
val test: Test
// Call and execute using KavaRef.
myResolver.copy().of(test).invoke("task_name")
```

This allows you to copy a new `MemberResolver` instance every time you call without repeating the reflection process and throwing an exception.

:::

### Java Usage

KavaRef is not recommended to be used directly in Java because its API design is based on Kotlin's features and syntax sugar.

If you need to use KavaRef in Java, you can do it in the following ways.

> The following example

```java
public class Main {

    public static void main(String[] args) {
        // Suppose this is an example of this Class.
        Test test;
        // Call and execute with KavaRef.
        KavaRef.resolveClass(Test.class)
            .method()
            .name("doTask")
            .parameters(String.class)
            .build()
            .get(0)
            .of(test)
            .invoke("task_name");
        // Or create KavaRef reflections using an instance.
        KavaRef.resolveObject(test)
            .method()
            .name("doTask")
            .parameters(String.class)
            .build()
            .get(0)
            .invoke("task_name");
    }
}
```

::: tip

When calling `KavaRef.resolveObject(...)` in Java, the passed `Class` object will also be used as the instance without any compilation error,
please use `KavaRef.resolveClass(...)` to reflect the members of a class.

:::