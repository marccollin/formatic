package com.formatic.core.form;

import com.formatic.core.access.FieldValueAccessor;

import java.util.List;

/**
 * Metadata cached by the bytecode builder, with the accessors it generated for the form's
 * fields.
 */
public record BytecodeAccessor(List<FormFieldMetadata> metadata, List<FieldValueAccessor> accessors)
        implements CachedFormMetadata {
    public BytecodeAccessor {
        metadata = List.copyOf(metadata);
        accessors = List.copyOf(accessors);
    }

    @Override
    public List<FormFieldMetadata> getMetadata() {
        return metadata;
    }
}
