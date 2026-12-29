package com.formatic.core.form;

import com.formatic.core.annotation.Form;
import com.formatic.core.annotation.FormTitle;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;

public class FormTitleResolver {
    private static final System.Logger LOG = System.getLogger(FormTitleResolver.class.getName());

    private FormTitleResolver() {}

    /**
     * The declared title ready to display: plain text as declared, a {@code #{key}} through
     * the lookup. Empty when the form declares none or the key has no message (logged).
     *
     * @throws ConstraintValidationException if the class declares both annotations
     */
    public static Optional<String> resolve(Class<?> formClass, Locale locale,
                                           BiFunction<String, Locale, Optional<String>> messages) {
        Objects.requireNonNull(locale, "locale");
        Objects.requireNonNull(messages, "messages");
        return find(formClass).flatMap(title -> {
            String key = key(title);
            if (key == null) {
                return Optional.of(title);
            }
            Optional<String> value = Objects.requireNonNull(messages.apply(key, locale), "message result");
            if (value.isEmpty()) {
                LOG.log(System.Logger.Level.WARNING,
                        "Missing form title message ''{0}'' for locale {1}; using no title", key, locale);
            }
            return value;
        });
    }

    /** Resolve the declared title from the application's standard Java resource bundle. */
    public static Optional<String> resolveBundle(Class<?> formClass, Locale locale, String baseName) {
        return resolve(formClass, locale, FormMessages.bundle(baseName));
    }

    /** The message key of a {@code #{key}} title, or null for plain text. */
    public static String key(String title) {
        return FormFieldLabels.isKey(title) ? title.substring(2, title.length() - 1) : null;
    }

    /**
     * The title as declared, plain text or {@code #{key}}, by {@link Form#title()} or by the deprecated
     * {@link com.formatic.core.annotation.FormTitle}, or empty when there is none.
     *
     * @throws ConstraintValidationException if the class declares both annotations
     */
    @SuppressWarnings("removal")
    public static Optional<String> find(Class<?> formClass) {
        Objects.requireNonNull(formClass, "formClass");

        Form form = formClass.getAnnotation(Form.class);
        var legacy = formClass.getAnnotation(FormTitle.class);
        if (form != null && legacy != null) {
            throw new ConstraintValidationException(formClass.getName()
                    + ": use @Form(title = ...) instead of @FormTitle, not both");
        }
        String title = form != null ? form.title() : legacy != null ? legacy.value() : "";
        return title.isBlank() ? Optional.empty() : Optional.of(title);
    }
}
