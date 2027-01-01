package com.formatic.core.form;

import java.util.List;

/** Metadata cached by the bytecode builder when generating its accessor class failed. */
public record ReflectionFallback(List<FormFieldMetadata> metadata) implements CachedFormMetadata {
    public ReflectionFallback {
        metadata = List.copyOf(metadata);
    }

    @Override
    public List<FormFieldMetadata> getMetadata() {
        return metadata;
    }
}
