package com.formatic.core.form;

import com.formatic.core.annotation.Form;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class FormTitleResolverTest {
    @Form(title = "#{order.title}")
    static class KeyForm {
    }

    @Form(title = "Order")
    static class TextForm {
    }

    @Form(submitLabel = "Save")
    static class NoTitleForm {
    }

    @Test
    void resolvesKeysAndKeepsPlainText() {
        assertThat(FormTitleResolver.resolve(KeyForm.class, Locale.FRENCH,
                (key, locale) -> key.equals("order.title") ? Optional.of("Commande") : Optional.empty()))
                .contains("Commande");
        assertThat(FormTitleResolver.resolve(TextForm.class, Locale.FRENCH, (key, locale) -> Optional.of("unused")))
                .contains("Order");
    }

    @Test
    void aKeyWithoutMessageOrNoTitleGivesNoTitle() {
        assertThat(FormTitleResolver.resolve(KeyForm.class, Locale.FRENCH, (key, locale) -> Optional.empty()))
                .isEmpty();
        assertThat(FormTitleResolver.resolve(NoTitleForm.class, Locale.FRENCH, (key, locale) -> Optional.of("x")))
                .isEmpty();
        assertThat(FormTitleResolver.resolve(Object.class, Locale.FRENCH, (key, locale) -> Optional.of("x")))
                .isEmpty();
    }

    @Test
    void extractsMessageKeys() {
        assertThat(FormTitleResolver.key("#{order.title}")).isEqualTo("order.title");
        assertThat(FormTitleResolver.key("Order")).isNull();
        assertThat(FormTitleResolver.key(null)).isNull();
    }
}
