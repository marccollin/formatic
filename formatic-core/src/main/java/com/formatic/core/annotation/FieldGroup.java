package com.formatic.core.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Declares a field group in {@link Form#groups()}. */
@Retention(RetentionPolicy.RUNTIME)
@Target({})
public @interface FieldGroup {
    /** The group name, as used by the fields' {@code group} attribute. */
    String name();

    /** The fieldset legend; {@code #{key}} is resolved like field labels. Empty means no legend. */
    String legend() default "";
}
