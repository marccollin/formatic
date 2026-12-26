package com.formatic.core.form;

import com.formatic.core.annotation.Form;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

/** Reads and resolves the per-form submit button label of {@link Form#submitLabel()}. */
public final class FormSubmitLabels {
    private static final System.Logger LOG = System.getLogger(FormSubmitLabels.class.getName());

    private FormSubmitLabels() {
    }

    /** The label as declared, plain text or {@code #{key}}, or empty when the form has none. */
    public static Optional<String> find(Class<?> formClass) {
        Objects.requireNonNull(formClass, "formClass");
        Form form = formClass.getAnnotation(Form.class);
        return form == null || form.submitLabel().isBlank() ? Optional.empty() : Optional.of(form.submitLabel());
    }

    /**
     * The label ready to display: plain text as declared, a {@code #{key}} through the lookup.
     * Empty when the form declares none or the key has no message; callers then use the
     * application-wide label.
     */
    public static Optional<String> resolve(Class<?> formClass, Locale locale,
                                           BiFunction<String, Locale, Optional<String>> messages) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(messages, "messages");
        return find(formClass).flatMap(label -> {
            String key = key(label);
            if (key == null) {
                return Optional.of(label);
            }
            Optional<String> value = Objects.requireNonNull(messages.apply(key, locale), "message result");
            if (value.isEmpty()) {
                LOG.log(System.Logger.Level.WARNING,
                        "Missing submit label message ''{0}'' for locale {1}; using the default label", key, locale);
            }
            return value;
        });
    }

    /** The message key of a {@code #{key}} label, or null for plain text. */
    public static String key(String label) {
        return FormFieldLabels.isKey(label) ? label.substring(2, label.length() - 1) : null;
    }
}
