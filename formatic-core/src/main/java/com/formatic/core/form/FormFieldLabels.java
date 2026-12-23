package com.formatic.core.form;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

/** Resolves explicitly marked labels without modifying cached metadata. */
public final class FormFieldLabels {
    private static final System.Logger LOG = System.getLogger(FormFieldLabels.class.getName());

    private FormFieldLabels() {
    }

    /**
     * Resolve labels and group legends of the form {@code #{key}} using an application-provided
     * lookup. Missing messages use the capitalized final segment of the submitted field name
     * (labels) or the capitalized group name (legends).
     */
    public static List<FormFieldMetadata> resolve(List<FormFieldMetadata> fields, Locale locale,
            BiFunction<String, Locale, Optional<String>> messages) {
        Objects.requireNonNull(fields, "fields");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(messages, "messages");
        return fields.stream().map(field -> {
            var copy = new FormFieldMetadata(field);
            if (isKey(field.getLabel())) {
                copy.setLabel(message(field.getLabel(), locale, messages, "form label", field.getName()));
            }
            if (isKey(field.getGroupLegend())) {
                copy.setGroupLegend(message(field.getGroupLegend(), locale, messages, "group legend", field.getGroup()));
            }
            return copy;
        }).toList();
    }

    private static boolean isKey(String text) {
        return text != null && text.startsWith("#{") && text.endsWith("}") && text.length() > 3;
    }

    private static String message(String text, Locale locale, BiFunction<String, Locale, Optional<String>> messages,
                                  String kind, String name) {
        String key = text.substring(2, text.length() - 1);
        Optional<String> value = Objects.requireNonNull(messages.apply(key, locale), "message result");
        if (value.isPresent()) {
            return value.get();
        }
        LOG.log(System.Logger.Level.WARNING, "Missing {0} message ''{1}'' for locale {2}; using ''{3}''",
                kind, key, locale, name);
        String last = name.substring(name.lastIndexOf('.') + 1);
        return last.isEmpty() ? name : last.substring(0, 1).toUpperCase(Locale.ROOT) + last.substring(1);
    }

    /** Resolve labels from the application's standard Java resource bundle. */
    public static List<FormFieldMetadata> resolveBundle(List<FormFieldMetadata> fields, Locale locale, String baseName) {
        return resolve(fields, locale, FormMessages.bundle(baseName));
    }
}
