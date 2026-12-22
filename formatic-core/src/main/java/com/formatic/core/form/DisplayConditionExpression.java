package com.formatic.core.form;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A parsed {@code displayCondition}: a field is shown only while another field of the
 * same form matches the condition.
 * <p>
 * Supported syntax, where {@code field} is the controlling field's submitted name:
 * <ul>
 *   <li>{@code field}: the field has a value (a checked checkbox, a selected option, non-empty text);</li>
 *   <li>{@code !field}: the field has no value;</li>
 *   <li>{@code field=a,b}: one of the field's values is {@code a} or {@code b};</li>
 *   <li>{@code field!=a,b}: none of the field's values is {@code a} or {@code b}.</li>
 * </ul>
 * Values are compared as the strings submitted by the browser: an unchecked checkbox
 * has no value, a checked single checkbox has the value {@code true}, an enum uses its name.
 */
public record DisplayConditionExpression(String field, Operator operator, List<String> values) {

    public enum Operator { PRESENT, ABSENT, EQUALS, NOT_EQUALS }

    private static final Pattern SYNTAX = Pattern.compile(
            "\\s*(!)?\\s*([A-Za-z_$][\\w$]*(?:\\.[A-Za-z_$][\\w$]*)*)\\s*(?:(!=|=)(.*))?");

    private static final Pattern VALUE = Pattern.compile("[^=!;,\"'<>&\\s]+(?: [^=!;,\"'<>&\\s]+)*");

    public DisplayConditionExpression {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(operator, "operator");
        values = List.copyOf(values);
    }

    /**
     * Parses a condition expression.
     *
     * @throws IllegalArgumentException if the expression is blank or malformed
     */
    public static DisplayConditionExpression parse(String expression) {
        if (expression == null || expression.isBlank()) {
            throw new IllegalArgumentException("displayCondition must not be blank");
        }
        Matcher matcher = SYNTAX.matcher(expression);
        if (!matcher.matches()) {
            throw invalid(expression);
        }
        boolean negated = matcher.group(1) != null;
        String field = matcher.group(2);
        String operator = matcher.group(3);
        if (operator == null) {
            return new DisplayConditionExpression(field, negated ? Operator.ABSENT : Operator.PRESENT, List.of());
        }
        if (negated) {
            throw invalid(expression);
        }
        List<String> values = Arrays.stream(matcher.group(4).split(",", -1)).map(String::trim).toList();
        if (values.stream().anyMatch(value -> value.isEmpty() || !VALUE.matcher(value).matches())) {
            throw invalid(expression);
        }
        return new DisplayConditionExpression(field, operator.equals("=") ? Operator.EQUALS : Operator.NOT_EQUALS, values);
    }

    /** The same condition with the controlling field name prefixed (for nested forms). */
    public DisplayConditionExpression withPrefix(String prefix) {
        return prefix == null || prefix.isEmpty() ? this : new DisplayConditionExpression(prefix + field, operator, values);
    }

    /** The canonical expression, as stored in {@link FormFieldMetadata#getDisplayCondition()}. */
    public String expression() {
        return switch (operator) {
            case PRESENT -> field;
            case ABSENT -> "!" + field;
            case EQUALS -> field + "=" + String.join(",", values);
            case NOT_EQUALS -> field + "!=" + String.join(",", values);
        };
    }

    /** Whether the controlling field's values, as {@link #submittedValues(Object) submitted strings}, match. */
    public boolean matches(Collection<String> actual) {
        return switch (operator) {
            case PRESENT -> !actual.isEmpty();
            case ABSENT -> actual.isEmpty();
            case EQUALS -> actual.stream().anyMatch(values::contains);
            case NOT_EQUALS -> actual.stream().noneMatch(values::contains);
        };
    }

    /**
     * The strings a browser would submit for a bound Java value: nothing for {@code null},
     * an empty string or {@code false}; one string per element for collections and arrays.
     */
    public static List<String> submittedValues(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof Collection<?> items) {
            items.forEach(item -> addSubmitted(result, item));
        } else if (value != null && value.getClass().isArray()) {
            for (int i = 0; i < java.lang.reflect.Array.getLength(value); i++) {
                addSubmitted(result, java.lang.reflect.Array.get(value, i));
            }
        } else {
            addSubmitted(result, value);
        }
        return result;
    }

    private static void addSubmitted(List<String> result, Object value) {
        if (value == null || Boolean.FALSE.equals(value)) {
            return;
        }
        String text = switch (value) {
            case Enum<?> choice -> choice.name();
            case BigDecimal decimal -> decimal.stripTrailingZeros().toPlainString();
            case Double number when number % 1 == 0 && !number.isInfinite() -> Long.toString(number.longValue());
            case Float number when number % 1 == 0 && !number.isInfinite() -> Long.toString(number.longValue());
            default -> value.toString();
        };
        if (!text.isEmpty()) {
            result.add(text);
        }
    }

    private static IllegalArgumentException invalid(String expression) {
        return new IllegalArgumentException("invalid displayCondition '" + expression
                + "': expected field, !field, field=value[,value] or field!=value[,value]");
    }
}
