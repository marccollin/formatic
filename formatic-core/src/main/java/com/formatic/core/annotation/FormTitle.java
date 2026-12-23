package com.formatic.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * The form title.
 *
 * @deprecated use {@link Form#title()}. A class cannot declare both annotations.
 */
@Deprecated(since = "0.3.0", forRemoval = true)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface FormTitle {
    String value() default "";
}
