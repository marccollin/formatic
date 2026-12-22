package com.formatic.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@FormInput
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface SelectInput {
    String cssClass() default "";

    String outerCssClass() default "";

    String name() default "";

    String label() default "";

    boolean disabled() default false;

    boolean required() default false;

    String[] options() default {}; //e.g., {"1:Yes", "0:No"}

    String optionsProvider() default "";
    /**
     * Name of another single-value select in the same form (or the same nested DTO)
     * that filters this select's options. Only options whose
     * {@link com.formatic.core.form.SelectRadioOption#getParent() parent} equals the
     * selected master value are shown.
     */
    String dependsOn() default "";

    boolean multiple() default false;

    int size() default -1;

    String defaultValue() default "";

}
