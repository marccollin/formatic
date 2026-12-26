package com.formatic.core.form;

import com.formatic.core.annotation.Form;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class FormSubmitLabelsTest {
    @Form(submitLabel = "#{order.save}")
    static class KeyForm {
    }

    @Form(submitLabel = "Place order")
    static class TextForm {
    }

    @Form(submitLabel = "  ")
    static class BlankForm {
    }

    @Test
    void findsTheDeclaredLabel() {
        assertThat(FormSubmitLabels.find(KeyForm.class)).contains("#{order.save}");
        assertThat(FormSubmitLabels.find(TextForm.class)).contains("Place order");
        assertThat(FormSubmitLabels.find(BlankForm.class)).isEmpty();
        assertThat(FormSubmitLabels.find(Object.class)).isEmpty();
    }

    @Test
    void resolvesKeysAndKeepsPlainText() {
        assertThat(FormSubmitLabels.resolve(KeyForm.class, Locale.FRENCH,
                (key, locale) -> key.equals("order.save") ? Optional.of("Enregistrer") : Optional.empty()))
                .contains("Enregistrer");
        assertThat(FormSubmitLabels.resolve(KeyForm.class, Locale.FRENCH, (key, locale) -> Optional.empty()))
                .isEmpty();
        assertThat(FormSubmitLabels.resolve(TextForm.class, Locale.FRENCH, (key, locale) -> Optional.of("unused")))
                .contains("Place order");
    }

    @Test
    void extractsMessageKeys() {
        assertThat(FormSubmitLabels.key("#{order.save}")).isEqualTo("order.save");
        assertThat(FormSubmitLabels.key("Place order")).isNull();
        assertThat(FormSubmitLabels.key("#{}")).isNull();
        assertThat(FormSubmitLabels.key(null)).isNull();
    }
}
