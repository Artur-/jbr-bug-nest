# JBR Crash Reproducer: AllowEnhancedClassRedefinition + Mockito + NestMembers

Reproducer for a JBR bug where `-XX:+AllowEnhancedClassRedefinition` causes a
JVM crash (SIGSEGV) when Mockito/ByteBuddy retransforms a class that has
NestMembers (i.e. a class with private inner classes).

No java agent is needed. The bug is purely in `VM_EnhancedRedefineClasses`
handling of `retransformClasses()` for classes with NestMembers attributes.

## Requirements

- JetBrains Runtime (JBR) with `-XX:+AllowEnhancedClassRedefinition` support
- Maven 3.x

## How to run

Build:

```bash
mvn package -DskipTests
```

**Without the flag (should pass):**

```bash
java -XX:+EnableDynamicAgentLoading \
  -cp "target/classes:target/lib/*" \
  test.NestCorruptionTest
```

**With the flag (crashes on affected JBR versions):**

```bash
java -XX:+EnableDynamicAgentLoading \
  -XX:+AllowEnhancedClassRedefinition \
  -cp "target/classes:target/lib/*" \
  test.NestCorruptionTest
```

## Expected results

| Configuration | Result |
|---------------|--------|
| No flag | All steps pass |
| `-XX:+AllowEnhancedClassRedefinition` | SIGSEGV crash |

## What happens

1. `ServiceClass` has a `private static class Inner` with a `private` constructor
2. The outer class accesses the inner class's private constructor via JEP 181
   nest-based access control (this is standard Java behavior)
3. `Mockito.mock(ServiceClass.class)` triggers ByteBuddy's inline mock maker,
   which calls `Instrumentation.retransformClasses(ServiceClass.class)`
4. With `-XX:+AllowEnhancedClassRedefinition`, the JVM uses
   `VM_EnhancedRedefineClasses` instead of the standard retransformation path
5. `VM_EnhancedRedefineClasses::do_topological_class_sorting()` crashes with
   SIGSEGV

## Crash stack trace

```
V  [libjvm.so]  VM_EnhancedRedefineClasses::do_topological_class_sorting()
```

## Tested on

- JBR-25.0.1+8-268.52-nomod (OpenJDK 25, aarch64)
