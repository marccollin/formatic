package com.formatic.core.access;

import java.lang.reflect.Field;

/** The fallback accessor, through an accessible {@link Field}. */
final class ReflectiveFieldValueAccessor implements FieldValueAccessor {
    private final Field field;
    private final boolean writable;

    ReflectiveFieldValueAccessor(Field field) {
        this.field = field;
        this.writable = FieldValueAccessors.writable(field);
    }

    @Override
    public Object get(Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(field + ": cannot read the field", exception);
        }
    }

    @Override
    public void set(Object owner, Object value) {
        if (!writable) {
            throw new IllegalStateException(FieldValueAccessors.notWritable(field));
        }
        try {
            field.set(owner, value);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(field + ": cannot write the field", exception);
        }
    }

    @Override
    public boolean writable() {
        return writable;
    }

    @Override
    public boolean generated() {
        return false;
    }
}
