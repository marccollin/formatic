package com.formatic.core.form;

import com.formatic.core.annotation.FieldGroup;
import com.formatic.core.annotation.Form;
import com.formatic.core.annotation.FormInput;
import com.formatic.core.annotation.NestedForm;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Field groups: the {@code group} attribute of input annotations and the {@link FieldGroup}
 * declarations of {@link Form#groups()}. Groups are flat and not prefixed by the nested path.
 */
public final class FormGroups {
    private static final Pattern NAME = Pattern.compile("[A-Za-z][A-Za-z0-9_-]*");

    private FormGroups() {}

    /**
     * Checks a group name: a letter followed by letters, digits, {@code _} or {@code -}.
     *
     * @throws ConstraintValidationException if the name is invalid
     */
    public static void checkName(String name, String location) {
        if (name == null || !NAME.matcher(name).matches()) {
            throw new ConstraintValidationException(location + ": invalid group name '" + name
                    + "' (expected a letter followed by letters, digits, '_' or '-')");
        }
    }

    /**
     * Reads the {@code group} attribute of a field's input annotation, or {@code null} when it is
     * empty. Input annotations that do not declare the attribute (custom ones) have no group.
     *
     * @throws ConstraintValidationException if the name is invalid
     */
    public static String resolve(Field field, String location) {
        for (Annotation annotation : field.getAnnotations()) {
            if (!annotation.annotationType().isAnnotationPresent(FormInput.class)) {
                continue;
            }
            String group;
            try {
                group = (String) annotation.annotationType().getMethod("group").invoke(annotation);
            } catch (NoSuchMethodException | ClassCastException exception) {
                continue;
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(location + ": cannot read group", exception);
            }
            if (group == null || group.isEmpty()) {
                continue;
            }
            checkName(group, location);
            return group;
        }
        return null;
    }

    /**
     * Checks that the fields of each group are contiguous in the given order.
     *
     * @throws ConstraintValidationException if a group is split by other fields
     */
    public static void validate(List<FormFieldMetadata> fields, String location) {
        Set<String> closed = new HashSet<>();
        String current = null;
        for (FormFieldMetadata field : fields) {
            String group = field.getGroup();
            if (Objects.equals(group, current)) {
                continue;
            }
            if (current != null) {
                closed.add(current);
            }
            if (group != null && closed.contains(group)) {
                throw new ConstraintValidationException(location + "." + field.getName() + ": fields of group '"
                        + group + "' must be contiguous");
            }
            current = group;
        }
    }

    /**
     * The groups declared by {@link Form#groups()} on a form class and on its {@link NestedForm}
     * DTOs, by name, in declaration order. Blank legends are {@code null}.
     *
     * @throws ConstraintValidationException if a name is invalid or declared twice
     */
    public static Map<String, String> declared(Class<?> formClass) {
        Objects.requireNonNull(formClass, "formClass");
        Map<String, String> result = new LinkedHashMap<>();
        collect(formClass, formClass.getName(), result, new HashSet<>());
        return result;
    }

    /**
     * Checks a form's groups and returns copies of its fields with their group legend set.
     *
     * @throws ConstraintValidationException if a group is split, a declaration is invalid,
     *                                       declared twice or used by no field
     */
    public static List<FormFieldMetadata> apply(Class<?> formClass, List<FormFieldMetadata> fields) {
        Objects.requireNonNull(fields, "fields");
        String location = formClass.getName();
        validate(fields, location);
        Map<String, String> legends = declared(formClass);
        Set<String> used = new HashSet<>();
        fields.forEach(field -> {
            if (field.getGroup() != null) used.add(field.getGroup());
        });
        for (String name : legends.keySet()) {
            if (!used.contains(name)) {
                throw new ConstraintValidationException(location + ": @FieldGroup '" + name
                        + "' is not used by any field");
            }
        }
        List<FormFieldMetadata> result = new ArrayList<>(fields.size());
        for (FormFieldMetadata source : fields) {
            FormFieldMetadata field = new FormFieldMetadata(source);
            field.setGroupLegend(field.getGroup() == null ? null : legends.get(field.getGroup()));
            result.add(field);
        }
        return result;
    }

    private static void collect(Class<?> type, String location, Map<String, String> result, Set<Class<?>> seen) {
        //A nested DTO used twice declares its groups once
        if (!seen.add(type)) {
            return;
        }
        Form form = type.getAnnotation(Form.class);
        if (form != null) {
            for (FieldGroup group : form.groups()) {
                checkName(group.name(), location);
                if (result.containsKey(group.name())) {
                    throw new ConstraintValidationException(location + ": @FieldGroup '" + group.name()
                            + "' is declared more than once");
                }
                result.put(group.name(), group.legend().isBlank() ? null : group.legend());
            }
        }
        for (Field field : type.getDeclaredFields()) {
            if (field.isAnnotationPresent(NestedForm.class)) {
                collect(field.getType(), location + "." + field.getName(), result, seen);
            }
        }
    }
}
