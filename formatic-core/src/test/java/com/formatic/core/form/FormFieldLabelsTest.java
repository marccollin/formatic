package com.formatic.core.form;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class FormFieldLabelsTest {
    @Test
    void resolvesPerLocaleWithoutChangingCachedMetadata() {
        var translated = new FormFieldMetadata("address.birthDate", FormFieldType.DATE, "#{birthDate}", 0);
        var literal = new FormFieldMetadata("firstName", FormFieldType.TEXT, "First name", 1);
        var fields = List.of(translated, literal);
        var english = FormFieldLabels.resolveBundle(fields, Locale.ENGLISH, "labels");
        var french = FormFieldLabels.resolveBundle(fields, Locale.FRENCH, "labels");
        assertThat(english.getFirst().getLabel()).isEqualTo("Birth date");
        assertThat(french.getFirst().getLabel()).isEqualTo("Date de naissance");
        assertThat(french.get(1).getLabel()).isEqualTo("First name");
        assertThat(translated.getLabel()).isEqualTo("#{birthDate}");
        assertThat(english.getFirst()).isNotSameAs(translated);
    }

    @Test
    void missingKeyFallsBackToFinalBindingNameAndLiteralsStayUnchanged() {
        var fields = List.of(
                new FormFieldMetadata("address.birthDate", FormFieldType.DATE, "#{missing}", 0),
                new FormFieldMetadata("name", FormFieldType.TEXT, "literal", 1),
                new FormFieldMetadata("other", FormFieldType.TEXT, "#{}", 2));
        var result = FormFieldLabels.resolve(fields, Locale.FRENCH, (key, locale) -> Optional.empty());
        assertThat(result).extracting(FormFieldMetadata::getLabel)
                .containsExactly("BirthDate", "literal", "#{}");
        assertThat(fields.getFirst().getLabel()).isEqualTo("#{missing}");
    }

    @Test
    void resolvesPlaceholdersHelpTextsTitlesAndOptionLabels() {
        var field = new FormFieldMetadata("payment", FormFieldType.RADIO, "Payment", 1);
        field.setPlaceholder("#{payment.placeholder}");
        field.setHelpText("#{payment.help}");
        field.setTitle("#{payment.title}");
        var visa = new SelectRadioOption("visa", "#{payment.visa}", "card");
        visa.setDisabled(true);
        var cash = new SelectRadioOption("cash", "Cash");
        field.setOptions(List.of(visa, cash));
        Map<String, String> french = Map.of("payment.placeholder", "Choisir",
                "payment.help", "Aide", "payment.title", "Info-bulle", "payment.visa", "Carte Visa");

        var resolved = FormFieldLabels.resolve(List.of(field), Locale.FRENCH,
                (key, locale) -> Optional.ofNullable(french.get(key))).getFirst();

        assertThat(resolved.getPlaceholder()).isEqualTo("Choisir");
        assertThat(resolved.getHelpText()).isEqualTo("Aide");
        assertThat(resolved.getTitle()).isEqualTo("Info-bulle");
        assertThat(resolved.getOptions()).extracting(SelectRadioOption::getLabel).containsExactly("Carte Visa", "Cash");
        var copy = resolved.getOptions().getFirst();
        assertThat(copy).isNotSameAs(visa);
        assertThat(copy.getParent()).isEqualTo("card");
        assertThat(copy.isDisabled()).isTrue();
        assertThat(resolved.getOptions().get(1)).isSameAs(cash);
        //The cached metadata and its options keep their keys.
        assertThat(field.getPlaceholder()).isEqualTo("#{payment.placeholder}");
        assertThat(visa.getLabel()).isEqualTo("#{payment.visa}");
    }

    @Test
    void missingTextMessagesGiveNoTextAndMissingOptionMessagesGiveTheValue() {
        var field = new FormFieldMetadata("payment", FormFieldType.SELECT, "Payment", 1);
        field.setPlaceholder("#{payment.placeholder}");
        field.setHelpText("#{payment.help}");
        field.setTitle("#{payment.title}");
        field.setOptions(List.of(new SelectRadioOption("visa", "#{payment.visa}")));

        var resolved = FormFieldLabels.resolve(List.of(field), Locale.FRENCH, (key, locale) -> Optional.empty())
                .getFirst();

        assertThat(resolved.getPlaceholder()).isNull();
        assertThat(resolved.getHelpText()).isNull();
        assertThat(resolved.getTitle()).isNull();
        assertThat(resolved.getOptions().getFirst().getLabel()).isEqualTo("visa");
    }

    @Test
    void fieldsWithoutKeysKeepTheirOptionList() {
        var field = new FormFieldMetadata("payment", FormFieldType.SELECT, "Payment", 1);
        var options = List.of(new SelectRadioOption("visa", "Visa"));
        field.setOptions(options);
        var resolved = FormFieldLabels.resolve(List.of(field), Locale.FRENCH, (key, locale) -> Optional.of("x"))
                .getFirst();
        assertThat(resolved.getOptions()).containsExactlyElementsOf(options);
        assertThat(resolved.getOptions().getFirst()).isSameAs(options.getFirst());
    }
}
