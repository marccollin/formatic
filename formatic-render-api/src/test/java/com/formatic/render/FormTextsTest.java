package com.formatic.render;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class FormTextsTest {
    @Test
    void resolvesKeysWithTheLookupAndKeepsEnglishDefaultsForMissingKeys() {
        Map<String, String> french = Map.of(FormTexts.SUBMIT_KEY, "Envoyer");
        var texts = FormTexts.resolve(Locale.FRENCH, (key, locale) ->
                locale.equals(Locale.FRENCH) ? Optional.ofNullable(french.get(key)) : Optional.empty());

        assertThat(texts).isEqualTo(new FormTexts("Envoyer", "Select…"));
        assertThat(FormTexts.resolve(Locale.ENGLISH, (key, locale) -> Optional.empty())).isEqualTo(FormTexts.DEFAULT);
        assertThatNullPointerException().isThrownBy(() -> FormTexts.resolve(Locale.ENGLISH, (key, locale) -> null));
    }

    @Test
    void resolvesKeysFromAResourceBundleWithItsParentAndNoSystemLocaleFallback() {
        assertThat(FormTexts.resolveBundle(Locale.FRENCH, "formatic-texts-test"))
                .isEqualTo(new FormTexts("Envoyer", "Pick one"));
        assertThat(FormTexts.resolveBundle(Locale.GERMAN, "formatic-texts-test"))
                .isEqualTo(new FormTexts("Submit", "Pick one"));
        assertThat(FormTexts.resolveBundle(Locale.FRENCH, "missing-bundle")).isEqualTo(FormTexts.DEFAULT);
    }

    @Test
    void renderModelDefaultsToEnglishTexts() {
        assertThat(new FormRenderModel(null, "", List.of()).texts()).isEqualTo(FormTexts.DEFAULT);
        assertThat(new FormRenderModel(null, "", List.of(), List.of(), null, Map.of(), null).texts())
                .isEqualTo(FormTexts.DEFAULT);
    }
}
