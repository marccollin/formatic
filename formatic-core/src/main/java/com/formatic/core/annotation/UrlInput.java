package com.formatic.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@FormInput
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface UrlInput {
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

    String pattern() default "";

    String title() default "";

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

    /**
     * Message of every server-side validation error of this field (see {@code @FormaticValidated}),
     * unless a rule-specific message below is set. Plain text is used literally; a
     * {@code #{key}} is a message key resolved for the request locale. Empty means the default
     * message of each rule.
     */
    String errorMessage() default "";

    /**
     * Server-side message when a required value is missing; takes precedence over
     * {@link #errorMessage()}. Plain text or a {@code #{key}} message key; empty means none.
     */
    String requiredMessage() default "";

    /**
     * Server-side message when the value does not match {@code pattern}; takes precedence over
     * {@link #errorMessage()}. Plain text or a {@code #{key}} message key; empty means none.
     */
    String patternMessage() default "";

    /**
     * Server-side message when the value is shorter than {@code minLength} or longer than
     * {@code maxLength}; takes precedence over {@link #errorMessage()}. Plain text or a
     * {@code #{key}} message key; empty means none.
     */
    String lengthMessage() default "";

    /**
     * Server-side message when the value is not well-formed (email, URL, color, date or time,
     * number); takes precedence over {@link #errorMessage()}. Plain text or a {@code #{key}}
     * message key; empty means none.
     */
    String formatMessage() default "";
}
