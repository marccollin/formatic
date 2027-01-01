package com.formatic.core.form;

import java.util.List;

/** Metadata cached by the bytecode builder once its accessor class is generated. */
public record BytecodeAccessor(List<FormFieldMetadata> metadata) implements CachedFormMetadata {
    public BytecodeAccessor {
        metadata = List.copyOf(metadata);
    }

    @Override
    public List<FormFieldMetadata> getMetadata() {
        return metadata;
    }
}
