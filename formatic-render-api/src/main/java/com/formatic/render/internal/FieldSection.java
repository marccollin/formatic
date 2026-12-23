package com.formatic.render.internal;

import java.util.List;

/**
 * A run of consecutive fields: either one field group, rendered as a {@code <fieldset>}, or
 * ungrouped fields ({@code group} is {@code null}). {@code legend} is {@code null} when the
 * group has none.
 */
public record FieldSection<T>(String group, String legend, List<T> fields) {
    public FieldSection {
        fields = List.copyOf(fields);
    }

    public boolean grouped() {
        return group != null;
    }
}
