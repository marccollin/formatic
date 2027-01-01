package com.formatic.core.access;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Accessors for the fields of form classes, in the application's {@link FormaticMode}:
 * <ul>
 *     <li>{@code REFLECTION}: through an accessible {@link Field};</li>
 *     <li>{@code BYTECODE}: through a small class generated once with Byte Buddy and defined as a
 *     nestmate of the field's class, so it reads and writes even a private field directly;</li>
 *     <li>{@code COMPILED}: through the {@code <Form>FormAccessor} class that the annotation
 *     processor generates next to the form class.</li>
 * </ul>
 * When the generated accessor is not available, for example when a module does not open the
 * form's package, or when the annotation processor did not run, the accessor falls back to
 * reflection. Set the mode once at startup, before forms are validated; with Spring Boot, the
 * {@code formatic.mode} property does it.
 */
public final class FieldValueAccessors {
    private static final System.Logger LOG = System.getLogger(FieldValueAccessors.class.getName());
    private static final String COMPILED_SUFFIX = "FormAccessor";

    private static final Map<FormaticMode, ClassValue<Map<String, FieldValueAccessor>>> CACHE =
            new EnumMap<>(FormaticMode.class);

    static {
        for (FormaticMode mode : FormaticMode.values()) {
            CACHE.put(mode, new ClassValue<>() {
                @Override
                protected Map<String, FieldValueAccessor> computeValue(Class<?> type) {
                    return new ConcurrentHashMap<>();
                }
            });
        }
    }

    private static volatile FormaticMode mode = FormaticMode.BYTECODE;

    private FieldValueAccessors() {
    }

    /** The application's mode; {@link FormaticMode#BYTECODE} unless set. */
    public static FormaticMode mode() {
        return mode;
    }

    /** Sets the application's mode. Call it once at startup, before forms are validated. */
    public static void mode(FormaticMode newMode) {
        mode = Objects.requireNonNull(newMode, "mode");
    }

    /** The accessor of an instance field in the application's mode. */
    public static FieldValueAccessor of(Field field) {
        return of(field, mode);
    }

    /**
     * The accessor of an instance field in the given mode, created on first use and then cached.
     *
     * @throws IllegalArgumentException if the field is static
     * @throws IllegalStateException if the field cannot be accessed at all, not even by reflection
     */
    public static FieldValueAccessor of(Field field, FormaticMode mode) {
        Objects.requireNonNull(mode, "mode");
        if (Modifier.isStatic(field.getModifiers())) {
            throw new IllegalArgumentException(field + ": static fields have no form value");
        }
        return CACHE.get(mode).get(field.getDeclaringClass())
                .computeIfAbsent(field.getName(), name -> create(field, mode));
    }

    private static FieldValueAccessor create(Field field, FormaticMode mode) {
        try {
            FieldValueAccessor accessor = switch (mode) {
                case REFLECTION -> null;
                case BYTECODE -> GeneratedFieldValueAccessors.generate(field);
                case COMPILED -> compiled(field);
            };
            if (accessor != null) {
                return accessor;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            LOG.log(System.Logger.Level.DEBUG, () -> "Cannot generate an accessor for " + field
                    + ", using reflection", exception);
        }
        return reflective(field);
    }

    private static FieldValueAccessor compiled(Field field) throws ReflectiveOperationException {
        Class<?> owner = field.getDeclaringClass();
        try {
            Class<?> generated = Class.forName(owner.getName() + COMPILED_SUFFIX, true, owner.getClassLoader());
            Method accessor = generated.getMethod("accessor", String.class);
            FieldValueAccessor result = (FieldValueAccessor) accessor.invoke(null, field.getName());
            if (result == null) {
                LOG.log(System.Logger.Level.DEBUG, "No compiled accessor for {0}, using reflection", field);
            }
            return result;
        } catch (ClassNotFoundException exception) {
            LOG.log(System.Logger.Level.DEBUG, "Generated class {0} not found, using reflection; is the annotation"
                    + " processor running?", owner.getName() + COMPILED_SUFFIX);
            return null;
        }
    }

    private static FieldValueAccessor reflective(Field field) {
        if (!field.trySetAccessible()) {
            throw new IllegalStateException(field + ": field is not accessible");
        }
        return new ReflectiveFieldValueAccessor(field);
    }

    static boolean writable(Field field) {
        return !Modifier.isFinal(field.getModifiers());
    }

    static String notWritable(Field field) {
        return field.getDeclaringClass().getSimpleName() + "." + field.getName()
                + ": cannot write a final field";
    }
}
