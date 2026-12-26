package com.formatic.core.form;

import java.util.List;

/**
 * Renderer-neutral form description without submitted values or validation errors.
 * The title and the submit button label may be null; a null submit label means the
 * consumer's default. The field list is copied and unmodifiable, but its
 * metadata elements remain shared and mutable; consumers must not mutate them.
 */
public record FormDefinition(String title, List<FormFieldMetadata> fields, String submitLabel) {
    public FormDefinition {
        fields = List.copyOf(fields);
    }

    public FormDefinition(String title, List<FormFieldMetadata> fields) {
        this(title, fields, null);
    }
}
