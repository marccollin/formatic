package com.formatic.core.form;

import java.lang.annotation.Annotation;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Server-side error messages declared on input annotations: {@code errorMessage} for every
 * rule of a field, and rule-specific messages ({@code requiredMessage}, {@code patternMessage},
 * {@code lengthMessage}, {@code rangeMessage}, {@code formatMessage}, {@code choiceMessage})
 * that take precedence over it.
 */
public final class FormErrorMessages {
    /** Annotation attribute of each rule kind, in declaration order. */
    public static final Map<String, String> ATTRIBUTES;

    static {
        var attributes = new LinkedHashMap<String, String>();
        for (String kind : new String[]{"required", "pattern", "length", "range", "format", "choice"}) {
            attributes.put(kind, kind + "Message");
        }
        ATTRIBUTES = Collections.unmodifiableMap(attributes);
    }

    private FormErrorMessages() {
    }

    /**
     * The rule kind of a violation code, with or without the {@code formatic.} prefix:
     * {@code required}, {@code pattern}, {@code length}, {@code range}, {@code format} or
     * {@code choice}.
     */
    public static String kind(String code) {
        String rule = code.startsWith("formatic.") ? code.substring("formatic.".length()) : code;
        return switch (rule) {
            case "required" -> "required";
            case "pattern" -> "pattern";
            case "minLength", "maxLength" -> "length";
            case "min", "max", "step", "temporalMin", "temporalMax", "timeRange", "temporalStep" -> "range";
            case "choice" -> "choice";
            default -> "format";
        };
    }

    /**
     * The message declared for a violation of {@code field}: its rule-specific message, else
     * its {@code errorMessage}, else {@code null} for the rule's default message. It may be
     * plain text or a {@code #{key}} message key; see {@link #key(String)}.
     */
    public static String declared(FormFieldMetadata field, String code) {
        String specific = field.getRuleMessages().get(kind(code));
        if (specific != null && !specific.isEmpty()) {
            return specific;
        }
        String general = field.getErrorMessage();
        return general == null || general.isEmpty() ? null : general;
    }

    /**
     * The message key of a {@code #{key}} message, or {@code null} for plain text. A key holds
     * letters, digits, {@code .}, {@code _} and {@code -}; anything else is plain text.
     */
    public static String key(String message) {
        if (!FormFieldLabels.isKey(message)) {
            return null;
        }
        String key = message.substring(2, message.length() - 1);
        return key.matches("[A-Za-z0-9._-]+") ? key : null;
    }

    /**
     * Copies the error message attributes of an input annotation into {@code metadata}:
     * a nonempty {@code errorMessage} and every nonempty rule-specific message the annotation
     * declares. Attributes the annotation does not declare are skipped.
     */
    public static void read(Annotation annotation, FormFieldMetadata metadata, String location) {
        String general = attribute(annotation, "errorMessage", location);
        if (general != null) {
            metadata.setErrorMessage(general);
        }
        ATTRIBUTES.forEach((kind, attribute) -> metadata.setRuleMessage(kind, attribute(annotation, attribute, location)));
    }

    private static String attribute(Annotation annotation, String name, String location) {
        try {
            String value = (String) annotation.annotationType().getMethod(name).invoke(annotation);
            return value == null || value.isEmpty() ? null : value;
        } catch (NoSuchMethodException | ClassCastException exception) {
            return null;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(location + ": cannot read " + name, exception);
        }
    }
}
