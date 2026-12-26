package com.formatic.render;

import com.formatic.core.form.FormMessages;
import com.formatic.core.form.FormSubmitLabels;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * Texts written by the bundled templates themselves, already localized. Applications
 * translate them with the message keys {@value #SUBMIT_KEY} and {@value #EMPTY_OPTION_KEY}
 * in their own message files; a missing key keeps the English default.
 *
 * @param submit      label of the submit button
 * @param emptyOption label of the empty first option of a single select
 */
public record FormTexts(String submit, String emptyOption) {
    /** Message key of the submit button label. */
    public static final String SUBMIT_KEY = "formatic.submit";
    /** Message key of the empty select option label. */
    public static final String EMPTY_OPTION_KEY = "formatic.select.empty";
    /** The English defaults. */
    public static final FormTexts DEFAULT = new FormTexts("Submit", "Select…");

    public FormTexts {
        Objects.requireNonNull(submit, "submit");
        Objects.requireNonNull(emptyOption, "emptyOption");
    }

    /** Resolve the texts with an application lookup, the same one used for field labels. */
    public static FormTexts resolve(Locale locale, BiFunction<String, Locale, Optional<String>> messages) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(messages, "messages");
        return new FormTexts(message(messages, SUBMIT_KEY, locale, DEFAULT.submit()),
                message(messages, EMPTY_OPTION_KEY, locale, DEFAULT.emptyOption()));
    }

    /**
     * Resolve the texts for one form: its {@code @Form(submitLabel = ...)}, when declared and
     * resolvable, replaces the application-wide submit label.
     */
    public static FormTexts resolve(Class<?> formClass, Locale locale,
                                    BiFunction<String, Locale, Optional<String>> messages) {
        FormTexts texts = resolve(locale, messages);
        return FormSubmitLabels.resolve(formClass, locale, messages)
                .map(label -> new FormTexts(label, texts.emptyOption()))
                .orElse(texts);
    }

    /** Resolve the texts from the application's standard Java resource bundle. */
    public static FormTexts resolveBundle(Locale locale, String baseName) {
        return resolve(locale, FormMessages.bundle(baseName));
    }

    /** Resolve one form's texts from the application's standard Java resource bundle. */
    public static FormTexts resolveBundle(Class<?> formClass, Locale locale, String baseName) {
        return resolve(formClass, locale, FormMessages.bundle(baseName));
    }

    private static String message(BiFunction<String, Locale, Optional<String>> messages, String key,
                                  Locale locale, String fallback) {
        return Objects.requireNonNull(messages.apply(key, locale), "message result").orElse(fallback);
    }
}
