package com.formatic.core.form;

import com.formatic.core.annotation.FormTitle;

import java.util.Objects;
import java.util.Optional;

public class FormTitleResolver {
    private FormTitleResolver() {}

    public static Optional<String> find(Class<?> formClass) {
        Objects.requireNonNull(formClass, "formClass");

        FormTitle annotation = formClass.getAnnotation(FormTitle.class);
        if (annotation == null || annotation.value().isBlank()) {
            return Optional.empty();
        }
        return Optional.of(annotation.value());
    }
}
