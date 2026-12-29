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
     * Server-side message when a submitted value is not one of the options; takes precedence over
     * {@link #errorMessage()}. Plain text or a {@code #{key}} message key; empty means none.
     */
    String choiceMessage() default "";
}
