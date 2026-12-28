package com.formatic.core.form;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Resolves the {@code #{key}} texts of form fields without modifying cached metadata:
 * labels, group legends, placeholders, help texts, {@code title} tooltips and option labels.
 */
public final class FormFieldLabels {
    private static final System.Logger LOG = System.getLogger(FormFieldLabels.class.getName());

    private FormFieldLabels() {
    }

    /**
     * Resolve the field texts of the form {@code #{key}} using an application-provided lookup.
     * Missing messages use the capitalized final segment of the submitted field name
     * (labels), the capitalized group name (legends), the option value (option labels), or
     * no text at all (placeholders, help texts and tooltips). Each is logged.
     */
    public static List<FormFieldMetadata> resolve(List<FormFieldMetadata> fields, Locale locale,
            BiFunction<String, Locale, Optional<String>> messages) {
        Objects.requireNonNull(fields, "fields");
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(messages, "messages");
        return fields.stream().map(field -> {
            var copy = new FormFieldMetadata(field);
            if (isKey(field.getLabel())) {
                copy.setLabel(message(field.getLabel(), locale, messages, "form label", field.getName())
                        .orElse(capitalized(field.getName())));
            }
            if (isKey(field.getGroupLegend())) {
                copy.setGroupLegend(message(field.getGroupLegend(), locale, messages, "group legend", field.getName())
                        .orElse(capitalized(field.getGroup())));
            }
            if (isKey(field.getPlaceholder())) {
                copy.setPlaceholder(message(field.getPlaceholder(), locale, messages, "placeholder", field.getName())
                        .orElse(null));
            }
            if (isKey(field.getHelpText())) {
                copy.setHelpText(message(field.getHelpText(), locale, messages, "help text", field.getName())
                        .orElse(null));
            }
            if (isKey(field.getTitle())) {
                copy.setTitle(message(field.getTitle(), locale, messages, "title", field.getName()).orElse(null));
            }
            if (field.getOptions() != null && field.getOptions().stream().anyMatch(o -> o != null && isKey(o.getLabel()))) {
                copy.setOptions(field.getOptions().stream().map(option -> {
                    if (option == null || !isKey(option.getLabel())) {
                        return option;
                    }
                    var resolved = new SelectRadioOption(option);
                    resolved.setLabel(message(option.getLabel(), locale, messages, "option label", field.getName())
                            .orElse(option.getValue()));
                    return resolved;
                }).toList());
            }
            return copy;
        }).toList();
    }

    static boolean isKey(String text) {
        return text != null && text.startsWith("#{") && text.endsWith("}") && text.length() > 3;
    }

    private static Optional<String> message(String text, Locale locale,
                                            BiFunction<String, Locale, Optional<String>> messages,
                                            String kind, String field) {
        String key = text.substring(2, text.length() - 1);
        Optional<String> value = Objects.requireNonNull(messages.apply(key, locale), "message result");
        if (value.isEmpty()) {
            LOG.log(System.Logger.Level.WARNING, "Missing {0} message ''{1}'' of field ''{2}'' for locale {3}",
                    kind, key, field, locale);
        }
        return value;
    }

    private static String capitalized(String name) {
        String last = name.substring(name.lastIndexOf('.') + 1);
        return last.isEmpty() ? name : last.substring(0, 1).toUpperCase(Locale.ROOT) + last.substring(1);
    }

    /** Resolve the field texts from the application's standard Java resource bundle. */
    public static List<FormFieldMetadata> resolveBundle(List<FormFieldMetadata> fields, Locale locale, String baseName) {
        return resolve(fields, locale, FormMessages.bundle(baseName));
    }
}
