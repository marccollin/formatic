package com.formatic.core.form;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Form-level checks for master-detail selects declared with {@code dependsOn}.
 * <p>
 * A dependent field must be a select whose master is another single-value select of
 * the same form. Chains (country, province, city) are allowed; cycles are not.
 */
public final class FormFieldDependencies {
    private FormFieldDependencies() {}

    public static void validate(List<FormFieldMetadata> fields, String location) {
        Map<String, FormFieldMetadata> byName = new HashMap<>();
        for (FormFieldMetadata field : fields) {
            byName.put(field.getName(), field);
        }
        for (FormFieldMetadata field : fields) {
            String master = field.getDependsOn();
            if (master == null) {
                continue;
            }
            String where = location + "." + field.getName();
            if (field.getType() != FormFieldType.SELECT) {
                throw new ConstraintValidationException(where + ": dependsOn requires a select");
            }
            if (master.equals(field.getName())) {
                throw new ConstraintValidationException(where + ": dependsOn cannot reference itself");
            }
            FormFieldMetadata parent = byName.get(master);
            if (parent == null) {
                throw new ConstraintValidationException(where + ": dependsOn references unknown field " + master);
            }
            if (parent.getType() != FormFieldType.SELECT || parent.isMultiple()) {
                throw new ConstraintValidationException(where + ": dependsOn must reference a single-value select, but "
                        + master + " is not");
            }
            Set<String> chain = new HashSet<>();
            chain.add(field.getName());
            for (FormFieldMetadata current = parent; current != null; current = byName.get(current.getDependsOn())) {
                if (!chain.add(current.getName())) {
                    throw new ConstraintValidationException(where + ": cyclic dependsOn chain");
                }
                if (current.getDependsOn() == null) {
                    break;
                }
            }
        }
    }
}
