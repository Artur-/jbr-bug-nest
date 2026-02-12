package test;

/**
 * A class with a private static inner class that has a private constructor.
 * The outer class accesses the inner class's private constructor via
 * JEP 181 nest-based access control.
 *
 * When ByteBuddy retransforms this class (via Mockito.mock()) and
 * -XX:+AllowEnhancedClassRedefinition is enabled, VM_EnhancedRedefineClasses
 * crashes in do_topological_class_sorting() with a SIGSEGV.
 */
public class ServiceClass {

    private static class Inner {
        private final String value;

        private Inner(String value) {
            this.value = value;
        }

        String getValue() {
            return value;
        }
    }

    public ServiceClass() {
        Inner inner = new Inner("from-constructor");
    }

    public static String createInner(String value) {
        Inner inner = new Inner(value);
        return inner.getValue();
    }
}
