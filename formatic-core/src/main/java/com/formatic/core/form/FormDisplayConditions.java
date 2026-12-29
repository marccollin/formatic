package com.formatic.core.form;

import com.formatic.core.annotation.FormInput;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Form-level rules for fields declared with a display condition ({@link DisplayConditionExpression}): configuration
 * checks when metadata is built, and server-side visibility when a submission is validated.
 */
public final class FormDisplayConditions {
    private FormDisplayConditions() {}

    /**
     * Checks that every condition parses, references another field of the same form that
     * can be controlled by the user, and that conditions do not form a cycle.
     */
    public static void validate(List<FormFieldMetadata> fields, String location) {
        Map<String, FormFieldMetadata> byName = index(fields);
        for (FormFieldMetadata field : fields) {
            if (!hasCondition(field)) {
                continue;
            }
            String where = location + "." + field.getName();
            DisplayConditionExpression condition = parse(field, where);
            FormFieldMetadata controller = byName.get(condition.field());
            if (controller == null) {
                throw new ConstraintValidationException(where + ": displayCondition references unknown field "
                        + condition.field());
            }
            if (controller == field) {
                throw new ConstraintValidationException(where + ": displayCondition cannot reference itself");
            }
            if (controller.getType() == FormFieldType.FILE || controller.getType() == FormFieldType.PASSWORD
                    || controller.getType() == FormFieldType.LABEL) {
                throw new ConstraintValidationException(where + ": displayCondition cannot depend on "
                        + controller.getType() + " field " + controller.getName());
            }
            Set<String> chain = new HashSet<>();
            chain.add(field.getName());
            for (FormFieldMetadata current = controller; current != null && hasCondition(current);
                 current = byName.get(parse(current, where).field())) {
                if (!chain.add(current.getName())) {
                    throw new ConstraintValidationException(where + ": cyclic displayCondition chain");
                }
            }
        }
    }

    /**
     * Reads the {@code displayCondition} attribute of a field's input annotation and returns
     * its canonical expression with the nested prefix applied, or {@code null} when it is empty.
     * Input annotations that do not declare the attribute (custom ones) have no condition.
     *
     * @throws ConstraintValidationException if the expression is malformed
     */
    public static String resolve(Field field, String prefix, String location) {
        for (Annotation annotation : field.getAnnotations()) {
            if (!annotation.annotationType().isAnnotationPresent(FormInput.class)) {
                continue;
            }
            String expression;
            try {
                expression = (String) annotation.annotationType().getMethod("displayCondition").invoke(annotation);
            } catch (NoSuchMethodException | ClassCastException exception) {
                continue;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(location + ": cannot read displayCondition", exception);
            }
            if (expression == null || expression.isEmpty()) {
                continue;
            }
            return canonical(expression, prefix, location);
        }
        return null;
    }

    /**
     * Parses an expression and returns its canonical form with the nested prefix applied.
     *
     * @throws ConstraintValidationException if the expression is malformed
     */
    public static String canonical(String expression, String prefix, String location) {
        try {
            return DisplayConditionExpression.parse(expression).withPrefix(prefix).expression();
        } catch (IllegalArgumentException exception) {
            throw new ConstraintValidationException(location + ": " + exception.getMessage());
        }
    }

    /**
     * Whether a field is shown for the given submission. A field is hidden when its
     * condition does not match, or when its controlling field is itself hidden.
     */
    public static boolean visible(FormFieldMetadata field, List<FormFieldMetadata> fields,
                                  Function<String, Object> values) {
        return visible(field, index(fields), values, new HashSet<>());
    }

    private static boolean visible(FormFieldMetadata field, Map<String, FormFieldMetadata> byName,
                                   Function<String, Object> values, Set<String> visiting) {
        if (!hasCondition(field)) {
            return true;
        }
        if (!visiting.add(field.getName())) {
            throw new IllegalArgumentException(field.getName() + ": cyclic displayCondition chain");
        }
        DisplayConditionExpression condition = DisplayConditionExpression.parse(field.getDisplayCondition());
        FormFieldMetadata controller = byName.get(condition.field());
        if (controller == null) {
            throw new IllegalArgumentException(field.getName() + ": displayCondition references unknown field "
                    + condition.field());
        }
        List<String> submitted = visible(controller, byName, values, visiting)
                ? DisplayConditionExpression.submittedValues(values.apply(controller.getName())) : List.of();
        return condition.matches(submitted);
    }

    private static DisplayConditionExpression parse(FormFieldMetadata field, String where) {
        try {
            return DisplayConditionExpression.parse(field.getDisplayCondition());
        } catch (IllegalArgumentException exception) {
            throw new ConstraintValidationException(where + ": " + exception.getMessage());
        }
    }

    private static boolean hasCondition(FormFieldMetadata field) {
        return field.getDisplayCondition() != null && !field.getDisplayCondition().isEmpty();
    }

    private static Map<String, FormFieldMetadata> index(List<FormFieldMetadata> fields) {
        Map<String, FormFieldMetadata> byName = new HashMap<>();
        fields.forEach(field -> byName.put(field.getName(), field));
        return byName;
    }
}
