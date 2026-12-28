package com.formatic.spring.render;

import com.formatic.core.form.FormTitleResolver;
import com.formatic.render.FormTexts;
import org.springframework.context.MessageSource;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

/** Resolves the bundled templates' texts and form titles through the application's Spring MessageSource. */
public final class SpringFormTexts {
    private SpringFormTexts() {
    }

    public static FormTexts resolve(MessageSource messages, Locale locale) {
        return FormTexts.resolve(locale, lookup(messages));
    }

    /** Resolve one form's texts, with its {@code @Form(submitLabel = ...)} when declared. */
    public static FormTexts resolve(Class<?> formClass, MessageSource messages, Locale locale) {
        return FormTexts.resolve(formClass, locale, lookup(messages));
    }

    /** The form's {@code @Form(title = ...)} ready to display, or empty when it has none. */
    public static Optional<String> title(Class<?> formClass, MessageSource messages, Locale locale) {
        return FormTitleResolver.resolve(formClass, locale, lookup(messages));
    }

    /** The MessageSource lookup shared by labels and texts; a missing key gives empty. */
    static BiFunction<String, Locale, Optional<String>> lookup(MessageSource messages) {
        Objects.requireNonNull(messages, "messages");
        return (key, locale) -> Optional.ofNullable(messages.getMessage(key, null, null, locale));
    }
}
