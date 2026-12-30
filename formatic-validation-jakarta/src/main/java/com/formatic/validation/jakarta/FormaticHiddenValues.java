package com.formatic.validation.jakarta;

import com.formatic.core.form.DisplayConditionExpression;
import com.formatic.core.form.FormDisplayConditions;
import com.formatic.core.form.FormFieldMetadata;
import com.formatic.validation.jakarta.FormaticConstraintValidator.Binding;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Values of fields hidden by their {@code displayCondition}. Browsers do not submit such a
 * field and validation skips it, but a client can still send a value for it directly, which
 * then reaches the form object unchecked. Call {@link #clear(Object)} after binding to drop
 * those values, or {@link #find(Object)} to reject the submission instead.
 *
 * <p>A field "has a value" by the same rule as display conditions: {@code null}, an empty
 * text, {@code false} and an empty collection or array have none, and neither has a primitive
 * field holding its default. This does not concern {@code @HiddenInput}, which is always
 * submitted. The form class must be supported by {@link FormaticValidated}.
 */
public final class FormaticHiddenValues {
    private FormaticHiddenValues() {
    }

    /** The paths, such as {@code billing.cardHolder}, of hidden fields that hold a value. */
    public static Set<String> find(Object form) {
        Objects.requireNonNull(form, "form");
        return hiddenWithValue(form).stream().map(binding -> binding.metadata().getName())
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new),
                        Collections::unmodifiableSet));
    }

    /**
     * Clears the hidden fields that hold a value, setting them to {@code null} or to their
     * primitive default, and returns their paths.
     *
     * @throws IllegalStateException if such a field cannot be written, as in a record
     */
    public static Set<String> clear(Object form) {
        Objects.requireNonNull(form, "form");
        var hidden = hiddenWithValue(form);
        hidden.forEach(binding -> binding.clear(form));
        return hidden.stream().map(binding -> binding.metadata().getName())
                .collect(Collectors.collectingAndThen(Collectors.toCollection(LinkedHashSet::new),
                        Collections::unmodifiableSet));
    }

    // Visibility is computed for the whole submission before anything is cleared.
    private static List<Binding> hiddenWithValue(Object form) {
        List<Binding> bindings = FormaticConstraintValidator.bindings(form.getClass());
        Map<String, Binding> byPath = bindings.stream().collect(Collectors.toMap(
                binding -> binding.metadata().getName(), Function.identity()));
        List<FormFieldMetadata> fields = bindings.stream().map(Binding::metadata).toList();
        Function<String, Object> values = path -> byPath.get(path).read(form);
        return bindings.stream()
                .filter(binding -> !FormDisplayConditions.visible(binding.metadata(), fields, values))
                .filter(binding -> hasValue(binding, binding.read(form)))
                .toList();
    }

    private static boolean hasValue(Binding binding, Object value) {
        Class<?> type = binding.fields().getLast().getType();
        if (type.isPrimitive()) {
            return !Objects.equals(value, Binding.defaultValue(type));
        }
        return !DisplayConditionExpression.submittedValues(value).isEmpty();
    }
}
