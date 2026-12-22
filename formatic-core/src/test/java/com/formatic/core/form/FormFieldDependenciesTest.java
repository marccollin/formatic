package com.formatic.core.form;

import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.RadioInput;
import com.formatic.core.annotation.SelectInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.handler.RadioInputHandler;
import com.formatic.core.annotation.handler.SelectInputHandler;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import com.formatic.core.service.OptionsProviderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FormFieldDependenciesTest {

    private final OptionsProviderService options = Mockito.mock(OptionsProviderService.class);
    private final ReflectionFormFieldMetadataBuilder builder = new ReflectionFormFieldMetadataBuilder(List.of(
            new TextInputHandler(), new SelectInputHandler(options), new RadioInputHandler(options)));

    static class Chain {
        @SelectInput(options = {"CA:Canada"}) String country;
        @SelectInput(options = {"QC:Quebec"}, dependsOn = "country") String province;
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "province") String city;
    }

    static class Customer {
        @NestedForm Address address;
    }

    static class Address {
        @SelectInput(options = {"QC:Quebec"}) String province;
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "province") String city;
    }

    static class UnknownMaster {
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "province") String city;
    }

    static class SelfReference {
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "city") String city;
    }

    static class TextMaster {
        @TextInput String province;
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "province") String city;
    }

    static class MultipleMaster {
        @SelectInput(options = {"QC:Quebec"}, multiple = true) List<String> province;
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "province") String city;
    }

    static class RadioMaster {
        @RadioInput(options = {"QC:Quebec"}) String province;
        @SelectInput(options = {"MTL:Montreal"}, dependsOn = "province") String city;
    }

    static class Cycle {
        @SelectInput(options = {"A:A"}, dependsOn = "second") String first;
        @SelectInput(options = {"B:B"}, dependsOn = "first") String second;
    }

    @Test
    void acceptsChainsOfDependentSelects() {
        assertThat(builder.buildMetadata(Chain.class))
                .extracting(FormFieldMetadata::getName, FormFieldMetadata::getDependsOn)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("country", null),
                        org.assertj.core.groups.Tuple.tuple("province", "country"),
                        org.assertj.core.groups.Tuple.tuple("city", "province"));
    }

    @Test
    void resolvesTheMasterInsideTheSameNestedForm() {
        assertThat(builder.buildMetadata(Customer.class))
                .filteredOn(field -> field.getName().equals("address.city"))
                .singleElement().extracting(FormFieldMetadata::getDependsOn).isEqualTo("address.province");
    }

    @ParameterizedTest
    @ValueSource(classes = {UnknownMaster.class, SelfReference.class, TextMaster.class,
            MultipleMaster.class, RadioMaster.class, Cycle.class})
    void rejectsInvalidDependencies(Class<?> type) {
        assertThatThrownBy(() -> builder.buildMetadata(type))
                .isInstanceOf(ConstraintValidationException.class)
                .hasMessageContaining("dependsOn");
    }

    @Test
    void copiesTheDependencyWithTheMetadata() {
        FormFieldMetadata source = new FormFieldMetadata("city", FormFieldType.SELECT, "City", 1);
        source.setDependsOn("province");
        assertThat(new FormFieldMetadata(source).getDependsOn()).isEqualTo("province");
        source.setDependsOn("");
        assertThat(source.getDependsOn()).isNull();
    }
}
