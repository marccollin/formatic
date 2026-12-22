package com.formatic.render.internal;

import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.form.FormFieldType;
import com.formatic.render.FormRenderModel;
import com.formatic.render.RenderField;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collection;

/** Shared form-level rules for the bundled renderers. */
public final class FormView {
    private static final String DEPENDENT_SELECT_SCRIPT = loadScript("formatic-dependent-select.js");

    private FormView() {
    }

    /**
     * The inline script that filters dependent selects, or {@code null} when no field of
     * the form declares {@code dependsOn}.
     */
    public static String dependentSelectScript(FormRenderModel form) {
        return dependentSelectScript(form.fields().stream().map(RenderField::metadata).toList());
    }

    /** Same as {@link #dependentSelectScript(FormRenderModel)} for a list of field metadata. */
    public static String dependentSelectScript(Collection<FormFieldMetadata> fields) {
        boolean dependent = fields.stream().anyMatch(field ->
                field.getType() == FormFieldType.SELECT && field.getDependsOn() != null);
        return dependent ? DEPENDENT_SELECT_SCRIPT : null;
    }

    private static String loadScript(String name) {
        try (InputStream in = FormView.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("Missing Formatic resource " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void validateAction(String action) {
        if (!action.isEmpty()) {
            URI uri = URI.create(action);
            if (!action.startsWith("/") || action.startsWith("//") || uri.getRawAuthority() != null) {
                throw new IllegalArgumentException("Form action must be empty or a root-relative application URL");
            }
        }
    }

    public static boolean multipart(FormRenderModel form) {
        return form.fields().stream().anyMatch(field -> field.metadata().getType() == FormFieldType.FILE);
    }
}
