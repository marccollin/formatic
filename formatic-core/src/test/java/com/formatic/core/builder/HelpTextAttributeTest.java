package com.formatic.core.builder;

import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.RadioInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.handler.RadioInputHandler;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.form.FormFieldMetadata;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HelpTextAttributeTest {
    static class Contact {
        @TextInput(helpText = "#{contact.name.help}")
        private String name;

        @RadioInput(options = {"mail:Mail", "phone:Phone"}, helpText = "How we reach you")
        private String channel;

        @TextInput
        private String note;

        @NestedForm
        private Address address;
    }

    static class Address {
        @TextInput(helpText = "Street and number")
        private String street;
    }

    @Test
    void runtimeBuildersReadTheHelpTextOfEveryFieldIncludingNestedOnes() {
        for (FormFieldMetadataBuilder builder : List.of(
                new ReflectionFormFieldMetadataBuilder(List.of(new TextInputHandler(), new RadioInputHandler(null))),
                new BytecodeFormFieldMetadataBuilder(List.of(new TextInputHandler(), new RadioInputHandler(null))))) {
            assertThat(builder.buildMetadata(Contact.class))
                    .extracting(FormFieldMetadata::getName, FormFieldMetadata::getHelpText)
                    .containsExactly(
                            org.assertj.core.groups.Tuple.tuple("name", "#{contact.name.help}"),
                            org.assertj.core.groups.Tuple.tuple("channel", "How we reach you"),
                            org.assertj.core.groups.Tuple.tuple("note", null),
                            org.assertj.core.groups.Tuple.tuple("address.street", "Street and number"));
        }
    }
}
