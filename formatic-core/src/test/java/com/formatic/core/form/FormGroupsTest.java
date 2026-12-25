package com.formatic.core.form;

import com.formatic.core.annotation.FieldGroup;
import com.formatic.core.annotation.Form;
import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class FormGroupsTest {
    private final ReflectionFormFieldMetadataBuilder builder =
            new ReflectionFormFieldMetadataBuilder(List.of(new TextInputHandler()));

    @Form(title = "Customer", groups = @FieldGroup(name = "identity", legend = "#{customer.identity}"))
    static class Customer {
        @TextInput(group = "identity") String firstName;
        @TextInput(group = "identity") String lastName;
        @NestedForm Address address;
        @TextInput(group = "extra") String note;
        @TextInput String comment;
    }

    @Form(groups = @FieldGroup(name = "address", legend = "Address"))
    static class Address {
        @TextInput(group = "address") String street;
        @TextInput(group = "address") String city;
    }

    @Test
    void setsGroupsAndLegendsDeclaredOnTheFormAndItsNestedDtos() {
        assertThat(builder.buildMetadata(Customer.class))
                .extracting(FormFieldMetadata::getName, FormFieldMetadata::getGroup, FormFieldMetadata::getGroupLegend)
                .containsExactly(
                        tuple("firstName", "identity", "#{customer.identity}"),
                        tuple("lastName", "identity", "#{customer.identity}"),
                        tuple("address.street", "address", "Address"),
                        tuple("address.city", "address", "Address"),
                        tuple("note", "extra", null),
                        tuple("comment", null, null));
        assertThat(FormGroups.declared(Customer.class)).containsExactly(
                Map.entry("identity", "#{customer.identity}"), Map.entry("address", "Address"));
    }

    static class Split {
        @TextInput(group = "a") String first;
        @TextInput String middle;
        @TextInput(group = "a") String last;
    }

    @Test
    void rejectsGroupsSplitByOtherFields() {
        assertThatThrownBy(() -> builder.buildMetadata(Split.class))
                .isInstanceOf(ConstraintValidationException.class)
                .hasMessageContaining("Split.last: fields of group 'a' must be contiguous");
    }

    @Form(groups = @FieldGroup(name = "unused"))
    static class Unused {
        @TextInput String name;
    }

    @Form(groups = @FieldGroup(name = "address"))
    static class Duplicate {
        @NestedForm Address address;
    }

    @Form(groups = @FieldGroup(name = "bad name"))
    static class BadDeclaration {
        @TextInput(group = "bad name") String name;
    }

    static class BadField {
        @TextInput(group = "1st") String name;
    }

    @Test
    void rejectsInvalidDeclarations() {
        assertThatThrownBy(() -> builder.buildMetadata(Unused.class))
                .hasMessageContaining("@FieldGroup 'unused' is not used by any field");
        assertThatThrownBy(() -> builder.buildMetadata(Duplicate.class))
                .hasMessageContaining("@FieldGroup 'address' is declared more than once");
        assertThatThrownBy(() -> builder.buildMetadata(BadDeclaration.class))
                .hasMessageContaining("invalid group name 'bad name'");
        assertThatThrownBy(() -> builder.buildMetadata(BadField.class))
                .hasMessageContaining("BadField.name: invalid group name '1st'");
    }

    static class TwoAddresses {
        @NestedForm Address billing;
        @NestedForm Address shipping;
    }

    @Test
    void aNestedDtoUsedTwiceSharesItsGroups() {
        assertThat(FormGroups.declared(TwoAddresses.class)).containsExactly(Map.entry("address", "Address"));
        assertThat(builder.buildMetadata(TwoAddresses.class)).extracting(FormFieldMetadata::getGroup)
                .containsOnly("address");
    }

    @Test
    void doesNotMutateTheGivenFields() {
        var field = new FormFieldMetadata("name", FormFieldType.TEXT, "Name", 0);
        field.setGroup("address");
        var result = FormGroups.apply(Address.class, List.of(field));
        assertThat(result.get(0).getGroupLegend()).isEqualTo("Address");
        assertThat(field.getGroupLegend()).isNull();
    }

    @Test
    void resolvesLegendMessagesLikeLabels() {
        var fields = builder.buildMetadata(Customer.class);
        var localized = FormFieldLabels.resolve(fields, Locale.FRENCH,
                (key, locale) -> key.equals("customer.identity") ? Optional.of("Identité") : Optional.empty());
        assertThat(localized).extracting(FormFieldMetadata::getGroupLegend)
                .containsExactly("Identité", "Identité", "Address", "Address", null, null);
        var missing = FormFieldLabels.resolve(fields, Locale.FRENCH, (key, locale) -> Optional.empty());
        assertThat(missing.get(0).getGroupLegend()).isEqualTo("Identity");
        assertThat(fields.get(0).getGroupLegend()).isEqualTo("#{customer.identity}");
    }

    @SuppressWarnings("removal")
    @com.formatic.core.annotation.FormTitle("Legacy")
    static class Legacy {}

    @SuppressWarnings("removal")
    @Form(title = "New")
    @com.formatic.core.annotation.FormTitle("Legacy")
    static class Both {}

    @Form
    static class Untitled {}

    @Test
    void findsTheTitleOnFormOrOnTheDeprecatedAnnotation() {
        assertThat(FormTitleResolver.find(Customer.class)).contains("Customer");
        assertThat(FormTitleResolver.find(Legacy.class)).contains("Legacy");
        assertThat(FormTitleResolver.find(Untitled.class)).isEmpty();
        assertThatThrownBy(() -> FormTitleResolver.find(Both.class))
                .isInstanceOf(ConstraintValidationException.class)
                .hasMessageContaining("not both");
    }
}
