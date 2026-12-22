package com.formatic.schema.json;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.formatic.core.form.ConstraintValidationException;
import com.formatic.core.form.DisplayConditionExpression;
import com.formatic.core.form.FormDataType;
import com.formatic.core.form.FormDisplayConditions;
import com.formatic.core.form.FormFieldMetadata;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Translates display conditions into Draft 2020-12 {@code if} schemas evaluated on the
 * object that holds both the conditional field and its controlling field.
 * <p>
 * The semantics match the HTML renderers and server validation: a field is shown while its
 * condition matches and its controlling field is itself shown, so a chain becomes the
 * conjunction of its conditions.
 */
final class DisplayConditionSchemas {
    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;

    private final Map<String, FormFieldMetadata> byName = new HashMap<>();

    DisplayConditionSchemas(List<FormFieldMetadata> fields) {
        try {
            FormDisplayConditions.validate(fields, "<form>");
        } catch (ConstraintValidationException exception) {
            throw new JsonSchemaExportException("<form>", exception.getMessage(), exception);
        }
        fields.forEach(field -> byName.put(field.getName(), field));
    }

    static boolean conditional(FormFieldMetadata field) {
        return field.getDisplayCondition() != null && !field.getDisplayCondition().isEmpty();
    }

    /** The {@code if} schema showing a conditional field, relative to its parent object. */
    JsonNode condition(FormFieldMetadata field) {
        List<JsonNode> conditions = new ArrayList<>();
        for (FormFieldMetadata current = field; conditional(current); ) {
            DisplayConditionExpression expression = DisplayConditionExpression.parse(current.getDisplayCondition());
            FormFieldMetadata controller = byName.get(expression.field());
            if (!parent(controller.getName()).equals(parent(field.getName()))) {
                throw new JsonSchemaExportException(field.getName(),
                        "displayCondition must reference a field of the same object");
            }
            conditions.add(condition(controller, expression));
            current = controller;
        }
        if (conditions.size() == 1) {
            return conditions.getFirst();
        }
        ObjectNode all = JSON.objectNode();
        conditions.forEach(all.putArray("allOf")::add);
        return all;
    }

    private JsonNode condition(FormFieldMetadata controller, DisplayConditionExpression expression) {
        return switch (expression.operator()) {
            case PRESENT -> present(controller);
            case ABSENT -> not(present(controller));
            case EQUALS -> equalsAny(controller, expression.values());
            case NOT_EQUALS -> not(equalsAny(controller, expression.values()));
        };
    }

    /** A value the browser would submit: true, non-empty text or selection, any number. */
    private JsonNode present(FormFieldMetadata controller) {
        ObjectNode value = JSON.objectNode();
        switch (type(controller)) {
            case BOOLEAN -> value.put("const", true);
            case STRING -> value.put("minLength", 1);
            case ARRAY -> value.put("minItems", 1);
            case INTEGER, NUMBER -> { }
        }
        return property(controller, value);
    }

    private JsonNode equalsAny(FormFieldMetadata controller, List<String> values) {
        FormDataType type = type(controller);
        if (type == FormDataType.ARRAY) {
            ArrayNode accepted = accepted(controller, controller.getItemDataType(), values);
            if (accepted == null) {
                return JSON.booleanNode(false);
            }
            ObjectNode contains = JSON.objectNode();
            contains.putObject("contains").set("enum", accepted);
            return property(controller, contains);
        }
        ArrayNode accepted = accepted(controller, type, values);
        if (accepted == null) {
            return JSON.booleanNode(false);
        }
        ObjectNode value = JSON.objectNode();
        value.set("enum", accepted);
        return property(controller, value);
    }

    /** The JSON values matching submitted strings, or null when none can match. */
    private ArrayNode accepted(FormFieldMetadata controller, FormDataType type, List<String> values) {
        ArrayNode accepted = JSON.arrayNode();
        for (String value : values) {
            switch (type) {
                case STRING -> accepted.add(value);
                case BOOLEAN -> {
                    //An unchecked checkbox submits nothing: only "true" can match.
                    if (value.equals("true")) {
                        accepted.add(true);
                    }
                }
                case INTEGER, NUMBER -> {
                    try {
                        accepted.add(new BigDecimal(value));
                    } catch (NumberFormatException exception) {
                        throw new JsonSchemaExportException(controller.getName(),
                                "displayCondition value '" + value + "' is not a number");
                    }
                }
                case ARRAY -> throw new JsonSchemaExportException(controller.getName(), "nested arrays are unsupported");
            }
        }
        return accepted.isEmpty() ? null : accepted;
    }

    private static JsonNode property(FormFieldMetadata controller, ObjectNode value) {
        String name = leaf(controller.getName());
        ObjectNode schema = JSON.objectNode();
        schema.putObject("properties").set(name, value);
        schema.putArray("required").add(name);
        return schema;
    }

    private static JsonNode not(JsonNode schema) {
        if (schema.isBoolean()) {
            return JSON.booleanNode(!schema.booleanValue());
        }
        ObjectNode not = JSON.objectNode();
        not.set("not", schema);
        return not;
    }

    private static FormDataType type(FormFieldMetadata controller) {
        if (controller.getDataType() == null) {
            throw new JsonSchemaExportException(controller.getName(), "unknown dataType");
        }
        return controller.getDataType();
    }

    static String parent(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(0, dot);
    }

    static String leaf(String name) {
        return name.substring(name.lastIndexOf('.') + 1);
    }

    /** The neutral UI contract representation: {@code {path, operator, values}}. */
    static ObjectNode uiCondition(FormFieldMetadata field) {
        DisplayConditionExpression expression = DisplayConditionExpression.parse(field.getDisplayCondition());
        ObjectNode node = JSON.objectNode();
        node.put("path", expression.field());
        node.put("operator", switch (expression.operator()) {
            case PRESENT -> "present";
            case ABSENT -> "absent";
            case EQUALS -> "in";
            case NOT_EQUALS -> "notIn";
        });
        if (!expression.values().isEmpty()) {
            expression.values().forEach(node.putArray("values")::add);
        }
        return node;
    }
}
