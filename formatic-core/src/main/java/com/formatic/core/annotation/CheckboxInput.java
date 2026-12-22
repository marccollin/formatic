package com.formatic.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@FormInput
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CheckboxInput {
    String cssClass() default "";

    String outerCssClass() default "";

    String name() default "";

    String label() default "";

    boolean disabled() default false;

    boolean required() default false;

    String[] options() default {}; //e.g., {"1:Yes", "0:No"}

    String optionsProvider() default "";

    boolean defaultChecked() default false;

    /**
     * Shows the field only while another field of the same form (or of the same nested DTO)
     * matches this condition: {@code field}, {@code !field}, {@code field=a,b} or
     * {@code field!=a,b}. While hidden, the field's controls are disabled, so they are not
     * submitted and their constraints are not checked. See
     * {@link com.formatic.core.form.DisplayConditionExpression}.
     */
    String displayCondition() default "";
}
