package com.formatic.render.internal;

import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.form.FormFieldType;
import com.formatic.core.form.FormSubmitLabels;
import com.formatic.core.form.FormTitleResolver;
import com.formatic.render.FormRenderModel;
import com.formatic.render.RenderField;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** Shared form-level rules for the bundled renderers. */
public final class FormView {
    private static final String DEPENDENT_SELECT_SCRIPT = loadScript("formatic-dependent-select.js");
    private static final String DISPLAY_CONDITION_SCRIPT = loadScript("formatic-display-condition.js");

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

    /**
     * The inline script that shows and hides conditional fields, or {@code null} when no
     * field of the form declares a display condition.
     */
    public static String displayConditionScript(FormRenderModel form) {
        return displayConditionScript(form.fields().stream().map(RenderField::metadata).toList());
    }

    /** Same as {@link #displayConditionScript(FormRenderModel)} for a list of field metadata. */
    public static String displayConditionScript(Collection<FormFieldMetadata> fields) {
        boolean conditional = fields.stream().anyMatch(field ->
                field.getDisplayCondition() != null && !field.getDisplayCondition().isEmpty());
        return conditional ? DISPLAY_CONDITION_SCRIPT : null;
    }

    /**
     * The form's fields as views, cut into sections: each field group, and each run of
     * ungrouped fields. Groups are contiguous (checked when metadata is built).
     */
    public static List<FieldSection<FieldView>> viewSections(FormRenderModel form) {
        return sections(form.fields().stream().map(field -> new FieldView(field, form.texts())).toList(),
                FieldView::metadata);
    }

    /** Same as {@link #viewSections(FormRenderModel)} for a list of field metadata. */
    public static List<FieldSection<FormFieldMetadata>> sections(List<FormFieldMetadata> fields) {
        return sections(fields, Function.identity());
    }

    private static <T> List<FieldSection<T>> sections(List<T> items, Function<T, FormFieldMetadata> metadata) {
        List<FieldSection<T>> result = new ArrayList<>();
        List<T> current = new ArrayList<>();
        FormFieldMetadata first = null;
        for (T item : items) {
            FormFieldMetadata field = metadata.apply(item);
            if (first != null && !Objects.equals(first.getGroup(), field.getGroup())) {
                result.add(new FieldSection<>(first.getGroup(), first.getGroupLegend(), current));
                current = new ArrayList<>();
                first = null;
            }
            if (first == null) first = field;
            current.add(item);
        }
        if (first != null) {
            result.add(new FieldSection<>(first.getGroup(), first.getGroupLegend(), current));
        }
        return result;
    }

    /**
     * The message key of the bound object's {@code @Form(submitLabel = "#{key}")}, or
     * {@code null} when it declares none or a plain-text label. For templates that resolve
     * messages themselves.
     */
    public static String submitKey(Object formData) {
        return formData == null ? null
                : FormSubmitLabels.find(formData.getClass()).map(FormSubmitLabels::key).orElse(null);
    }

    /**
     * The bound object's plain-text {@code @Form(submitLabel = ...)}, or {@code null} when it
     * declares none or a message key.
     */
    public static String submitText(Object formData) {
        return formData == null ? null : FormSubmitLabels.find(formData.getClass())
                .filter(label -> FormSubmitLabels.key(label) == null).orElse(null);
    }

    /**
     * The message key of the bound object's {@code @Form(title = "#{key}")}, or {@code null}
     * when it declares none or a plain-text title. For templates that resolve messages themselves.
     */
    public static String titleKey(Object formData) {
        return formData == null ? null
                : FormTitleResolver.find(formData.getClass()).map(FormTitleResolver::key).orElse(null);
    }

    /**
     * The bound object's plain-text {@code @Form(title = ...)}, or {@code null} when it
     * declares none or a message key.
     */
    public static String titleText(Object formData) {
        return formData == null ? null : FormTitleResolver.find(formData.getClass())
                .filter(title -> FormTitleResolver.key(title) == null).orElse(null);
    }

    static String loadScript(String name) {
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
