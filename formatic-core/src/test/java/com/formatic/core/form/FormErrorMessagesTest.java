package com.formatic.core.form;

import com.formatic.core.annotation.DateInput;
import com.formatic.core.annotation.PasswordInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.TextareaInput;
import com.formatic.core.annotation.handler.DateInputHandler;
import com.formatic.core.annotation.handler.PasswordInputHandler;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.annotation.handler.TextareaInputHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class FormErrorMessagesTest {
    static class Fields {
        @TextInput(required = true, minLength = 2, requiredMessage = "#{name.required}", lengthMessage = "Too short",
                errorMessage = "Invalid")
        private String name;

        @PasswordInput(errorMessage = "Bad password")
        private String password;

        @TextareaInput(lengthMessage = "Too long")
        private String comment;

        @DateInput(rangeMessage = "Out of range", formatMessage = "Not a date")
        private String date;

        @TextInput
        private String plain;
    }

    @ParameterizedTest
    @CsvSource({"required,required", "formatic.pattern,pattern", "minLength,length", "maxLength,length",
            "min,range", "max,range", "step,range", "temporalMin,range", "temporalMax,range", "timeRange,range",
            "temporalStep,range", "email,format", "url,format", "color,format", "temporal,format",
            "number,format", "format,format", "formatic.choice,choice"})
    void mapsEveryRuleCodeToItsKind(String code, String kind) {
        assertThat(FormErrorMessages.kind(code)).isEqualTo(kind);
    }

    @Test
    void handlersReadEveryDeclaredMessage() throws Exception {
        var name = new TextInputHandler().handle(Fields.class.getDeclaredField("name"));
        assertThat(name.getErrorMessage()).isEqualTo("Invalid");
        assertThat(name.getRuleMessages()).isEqualTo(Map.of("required", "#{name.required}", "length", "Too short"));
        //PasswordInput declared errorMessage but ignored it before.
        assertThat(new PasswordInputHandler().handle(Fields.class.getDeclaredField("password")).getErrorMessage())
                .isEqualTo("Bad password");
        assertThat(new TextareaInputHandler().handle(Fields.class.getDeclaredField("comment")).getRuleMessages())
                .isEqualTo(Map.of("length", "Too long"));
        assertThat(new DateInputHandler().handle(Fields.class.getDeclaredField("date")).getRuleMessages())
                .isEqualTo(Map.of("range", "Out of range", "format", "Not a date"));
        assertThat(new TextInputHandler().handle(Fields.class.getDeclaredField("plain")).getRuleMessages()).isEmpty();
    }

    @Test
    void ruleMessageThenErrorMessageThenTheDefault() throws Exception {
        var name = new TextInputHandler().handle(Fields.class.getDeclaredField("name"));
        assertThat(FormErrorMessages.declared(name, "formatic.required")).isEqualTo("#{name.required}");
        assertThat(FormErrorMessages.declared(name, "minLength")).isEqualTo("Too short");
        assertThat(FormErrorMessages.declared(name, "pattern")).isEqualTo("Invalid");
        var plain = new TextInputHandler().handle(Fields.class.getDeclaredField("plain"));
        assertThat(FormErrorMessages.declared(plain, "required")).isNull();
    }

    @Test
    void validatorViolationsCarryTheDeclaredMessage() throws Exception {
        var name = new TextInputHandler().handle(Fields.class.getDeclaredField("name"));
        var validator = new FormValueValidator();
        assertThat(validator.validate(List.of(name), path -> ""))
                .extracting(FormValueViolation::code, FormValueViolation::message)
                .containsExactly(tuple("formatic.required", "#{name.required}"));
        assertThat(validator.validate(List.of(name), path -> "a"))
                .extracting(FormValueViolation::code, FormValueViolation::message)
                .containsExactly(tuple("formatic.minLength", "Too short"));
    }

    @Test
    void keysAreRestrictedToMessageKeyCharacters() {
        assertThat(FormErrorMessages.key("#{contact.name-required_1}")).isEqualTo("contact.name-required_1");
        assertThat(FormErrorMessages.key("#{a b}")).isNull();
        assertThat(FormErrorMessages.key("#{a}{b}")).isNull();
        assertThat(FormErrorMessages.key("Plain")).isNull();
        assertThat(FormErrorMessages.key(null)).isNull();
    }

    @Test
    void copiesKeepTheirOwnRuleMessages() throws Exception {
        var name = new TextInputHandler().handle(Fields.class.getDeclaredField("name"));
        var copy = new FormFieldMetadata(name);
        copy.setRuleMessage("required", null);
        assertThat(copy.getRuleMessages()).containsOnlyKeys("length");
        assertThat(name.getRuleMessages()).containsOnlyKeys("required", "length");
    }
}
