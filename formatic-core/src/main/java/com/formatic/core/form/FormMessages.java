package com.formatic.core.form;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.BiFunction;

/**
 * Message lookups shared by label and text resolution: a function from a message key and
 * a locale to the message, or empty when the application does not define it.
 */
public final class FormMessages {
    private FormMessages() {
    }

    /**
     * A lookup reading the application's Java resource bundle {@code baseName}, for example
     * {@code messages} for {@code messages.properties} and {@code messages_fr.properties}.
     */
    public static BiFunction<String, Locale, Optional<String>> bundle(String baseName) {
        Objects.requireNonNull(baseName, "baseName");
        return (key, locale) -> {
            try {
                return Optional.of(ResourceBundle.getBundle(baseName, locale,
                        ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT)).getString(key));
            } catch (MissingResourceException e) {
                return Optional.empty();
            }
        };
    }
}
