package com.formatic.core.access;

/**
 * Reads and writes one field of a form object, without the caller using reflection.
 * Obtain one with {@link FieldValueAccessors#of(java.lang.reflect.Field)}.
 */
public interface FieldValueAccessor {
    /** The field's value in {@code owner}, boxed for a primitive field. */
    Object get(Object owner);

    /**
     * Sets the field's value in {@code owner}. A primitive field needs a non-null value of its
     * wrapper type.
     *
     * @throws IllegalStateException if the field is not {@link #writable() writable}
     */
    void set(Object owner, Object value);

    /** Whether {@link #set(Object, Object)} is allowed: {@code false} for a final field, as in a record. */
    boolean writable();

    /** Whether this accessor is a generated class rather than a reflective fallback. */
    boolean generated();
}
