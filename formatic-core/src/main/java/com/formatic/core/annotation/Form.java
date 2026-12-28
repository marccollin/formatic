package com.formatic.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Form-level settings of a form DTO.
 *
 * <pre>{@code
 * @Form(title = "#{customer.title}", submitLabel = "#{customer.save}", groups = {
 *     @FieldGroup(name = "identity", legend = "#{customer.identity}"),
 *     @FieldGroup(name = "address", legend = "Address")
 * })
 * public class CustomerForm { ... }
 * }</pre>
 *
 * Group declarations may also be placed on a {@link NestedForm} DTO; a group name may be
 * declared only once per form.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Form {
    /**
     * The form title, as plain text or a {@code #{key}} message key, or empty for none.
     * A key without a message gives no title. The starter templates prefer it to the
     * {@code formName} model attribute.
     */
    String title() default "";

    /**
     * Label of this form's submit button, as plain text or a {@code #{key}} message key, or
     * empty for the application-wide label (message key {@code formatic.submit}, else
     * "Submit"). A key without a message also falls back to that label. Ignored on a
     * {@link NestedForm} DTO.
     */
    String submitLabel() default "";

    /**
     * Legends of the field groups used by the form's fields ({@code group} attribute).
     * A group used by fields but not declared here is rendered without a legend.
     */
    FieldGroup[] groups() default {};
}
