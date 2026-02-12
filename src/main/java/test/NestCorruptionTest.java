package test;

import org.mockito.Mockito;

/**
 * Reproducer for JBR bug: -XX:+AllowEnhancedClassRedefinition causes JVM crash
 * when Mockito/ByteBuddy retransforms a class that has NestMembers.
 *
 * No java agent is needed — the bug is purely in VM_EnhancedRedefineClasses
 * handling of retransformClasses() for classes with private inner classes.
 *
 * Expected:
 *   Without the flag: all steps pass
 *   With the flag: SIGSEGV in VM_EnhancedRedefineClasses::do_topological_class_sorting()
 */
public class NestCorruptionTest {

    public static void main(String[] args) {
        // Step 1: Verify nest access works
        System.out.println("Step 1: Nest access (before mock)");
        try {
            String result = ServiceClass.createInner("before-mock");
            System.out.println("[OK] ServiceClass.createInner() = " + result);
        } catch (Throwable e) {
            System.out.println("[FAIL] " + e);
            System.exit(1);
        }

        // Step 2: Mock ServiceClass — ByteBuddy calls retransformClasses()
        // With -XX:+AllowEnhancedClassRedefinition this triggers
        // VM_EnhancedRedefineClasses which crashes on the NestMembers
        System.out.println("\nStep 2: Mockito.mock(ServiceClass.class)");
        try {
            ServiceClass mock = Mockito.mock(ServiceClass.class);
            System.out.println("[OK] Mock created: " + mock.getClass().getName());
        } catch (Throwable e) {
            System.out.println("[FAIL] Mock creation failed:");
            Throwable t = e;
            while (t != null) {
                System.out.println("  " + t.getClass().getName() + ": "
                        + t.getMessage());
                t = t.getCause();
            }
            // Don't exit — continue to test nest access
        }

        // Step 3: Try nest access again
        System.out.println("\nStep 3: Nest access (after mock)");
        try {
            String result = ServiceClass.createInner("after-mock");
            System.out.println("[OK] ServiceClass.createInner() = " + result);
        } catch (IllegalAccessError e) {
            System.out.println("[FAIL] NestMembers corrupted! " + e.getMessage());
            System.exit(1);
        }

        System.out.println("\n[ALL PASSED]");
    }
}
