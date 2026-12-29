package com.formatic.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@FormInput
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface TextareaInput {
    String cssClass() default "";

    String outerCssClass() default "";

    String name() default "";

    String label() default "";

    boolean disabled() default false;

    boolean required() default false;

    String placeholder() default "";

    String defaultValue() default "";

    boolean readonly() default false;

    int minLength() default -1;

    int maxLength() default -1;

    int rows() default 4;

    int cols() default 40;

    String wrap() default "soft"; //soft | hard | off (non-standard but commonly supported)

    /**
     * Shows the field only while another field of the same form (or of the same nested DTO)
     * matches this condition: {@code field}, {@code !field}, {@code field=a,b} or
     * {@code field!=a,b}. While hidden, the field's controls are disabled, so they are not
     * submitted and their constraints are not checked. See
     * {@link com.formatic.core.form.DisplayConditionExpression}.
     */
    String displayCondition() default "";

    /**
     * Name of the field group this field belongs to. Fields of one group are rendered together
     * in a {@code <fieldset>}; they must be contiguous in the form's order. The group's legend
     * is declared with {@link FieldGroup} in {@link Form#groups()}. Empty means no group.
     */
    String group() default "";

    /**
     * Help text rendered under the field and linked to it with {@code aria-describedby}, as
     * plain text or a {@code #{key}} message key. Empty means no help text.
     */
    String helpText() default "";
}
