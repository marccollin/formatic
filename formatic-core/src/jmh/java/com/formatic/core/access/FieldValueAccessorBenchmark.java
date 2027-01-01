package com.formatic.core.access;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

import java.lang.reflect.Field;
import java.util.concurrent.TimeUnit;

/**
 * Reads a form's five fields in each {@link FormaticMode}: through accessible {@link Field}s,
 * through the classes generated with Byte Buddy, and through accessors written as the annotation
 * processor generates them.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
public class FieldValueAccessorBenchmark {
    public static class Contact {
        private String name = "Alice";
        private String email = "alice@example.com";
        private boolean callBack = true;
        private String callBackTime = "After 5 pm";
        private int attempts = 3;

        public String getName() { return name; }
        public String getEmail() { return email; }
        public boolean isCallBack() { return callBack; }
        public String getCallBackTime() { return callBackTime; }
        public int getAttempts() { return attempts; }
    }

    private static final String[] NAMES = {"name", "email", "callBack", "callBackTime", "attempts"};

    private final Contact contact = new Contact();
    private Field[] fields;
    private FieldValueAccessor[] accessors;
    private FieldValueAccessor[] compiled;

    @Setup
    public void setUp() throws NoSuchFieldException {
        fields = new Field[NAMES.length];
        accessors = new FieldValueAccessor[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            fields[i] = Contact.class.getDeclaredField(NAMES[i]);
            fields[i].setAccessible(true);
            accessors[i] = FieldValueAccessors.of(fields[i]);
            if (!accessors[i].generated()) {
                throw new IllegalStateException(NAMES[i] + ": accessor was not generated");
            }
        }
        // The same code as a <Form>FormAccessor class: the processor uses getters for private fields.
        compiled = new FieldValueAccessor[] {
                new CompiledFieldValueAccessor("Contact.name", owner -> ((Contact) owner).getName(), null),
                new CompiledFieldValueAccessor("Contact.email", owner -> ((Contact) owner).getEmail(), null),
                new CompiledFieldValueAccessor("Contact.callBack", owner -> ((Contact) owner).isCallBack(), null),
                new CompiledFieldValueAccessor("Contact.callBackTime", owner -> ((Contact) owner).getCallBackTime(), null),
                new CompiledFieldValueAccessor("Contact.attempts", owner -> ((Contact) owner).getAttempts(), null)};
    }

    @Benchmark
    public int compiledAccessor() {
        int hash = 0;
        for (FieldValueAccessor accessor : compiled) {
            hash += accessor.get(contact).hashCode();
        }
        return hash;
    }

    @Benchmark
    public int reflection() throws IllegalAccessException {
        int hash = 0;
        for (Field field : fields) {
            hash += field.get(contact).hashCode();
        }
        return hash;
    }

    @Benchmark
    public int generatedAccessor() {
        int hash = 0;
        for (FieldValueAccessor accessor : accessors) {
            hash += accessor.get(contact).hashCode();
        }
        return hash;
    }
}
