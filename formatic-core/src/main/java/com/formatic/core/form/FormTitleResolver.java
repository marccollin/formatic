package com.formatic.core.form;

import com.formatic.core.annotation.Form;

import java.util.Objects;
import java.util.Optional;

public class FormTitleResolver {
    private FormTitleResolver() {}

    /**
     * The title declared by {@link Form#title()} or by the deprecated
     * {@link com.formatic.core.annotation.FormTitle}, or empty when there is none.
     *
     * @throws ConstraintValidationException if the class declares both annotations
     */
    @SuppressWarnings("removal")
    public static Optional<String> find(Class<?> formClass) {
        Objects.requireNonNull(formClass, "formClass");

        Form form = formClass.getAnnotation(Form.class);
        var legacy = formClass.getAnnotation(com.formatic.core.annotation.FormTitle.class);
        if (form != null && legacy != null) {
            throw new ConstraintValidationException(formClass.getName()
                    + ": use @Form(title = ...) instead of @FormTitle, not both");
        }
        String title = form != null ? form.title() : legacy != null ? legacy.value() : "";
        return title.isBlank() ? Optional.empty() : Optional.of(title);
    }
}
