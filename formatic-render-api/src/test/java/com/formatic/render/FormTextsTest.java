package com.formatic.render;

import com.formatic.core.annotation.Form;
import com.formatic.render.internal.FormView;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;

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

    @Form(submitLabel = "#{order.save}")
    static class KeyForm {
    }

    @Form(submitLabel = "Place order")
    static class TextForm {
    }

    @Form(title = "#{order.title}")
    static class KeyTitleForm {
    }

    @Form(title = "No label")
    static class NoLabelForm {
    }

    @Test
    void perFormSubmitLabelReplacesTheApplicationWideOne() {
        Map<String, String> french = Map.of(FormTexts.SUBMIT_KEY, "Envoyer", "order.save", "Enregistrer");
        BiFunction<String, Locale, Optional<String>> lookup = (key, locale) ->
                locale.equals(Locale.FRENCH) ? Optional.ofNullable(french.get(key)) : Optional.empty();

        assertThat(FormTexts.resolve(KeyForm.class, Locale.FRENCH, lookup))
                .isEqualTo(new FormTexts("Enregistrer", "Select…"));
        assertThat(FormTexts.resolve(TextForm.class, Locale.FRENCH, lookup))
                .isEqualTo(new FormTexts("Place order", "Select…"));
        //A key without a message and a form without a label both keep the application-wide label.
        assertThat(FormTexts.resolve(KeyForm.class, Locale.ENGLISH, lookup)).isEqualTo(FormTexts.DEFAULT);
        assertThat(FormTexts.resolve(NoLabelForm.class, Locale.FRENCH, lookup))
                .isEqualTo(new FormTexts("Envoyer", "Select…"));
        assertThat(FormTexts.resolve(Object.class, Locale.FRENCH, lookup))
                .isEqualTo(new FormTexts("Envoyer", "Select…"));
    }

    @Test
    void templateHelpersSplitKeysFromPlainText() {
        assertThat(FormView.submitKey(new KeyForm())).isEqualTo("order.save");
        assertThat(FormView.submitText(new KeyForm())).isNull();
        assertThat(FormView.submitKey(new TextForm())).isNull();
        assertThat(FormView.submitText(new TextForm())).isEqualTo("Place order");
        assertThat(FormView.submitKey(new NoLabelForm())).isNull();
        assertThat(FormView.submitText(new NoLabelForm())).isNull();
        assertThat(FormView.submitKey(null)).isNull();
        assertThat(FormView.submitText(null)).isNull();

        assertThat(FormView.titleKey(new KeyTitleForm())).isEqualTo("order.title");
        assertThat(FormView.titleText(new KeyTitleForm())).isNull();
        assertThat(FormView.titleKey(new NoLabelForm())).isNull();
        assertThat(FormView.titleText(new NoLabelForm())).isEqualTo("No label");
        assertThat(FormView.titleKey(new TextForm())).isNull();
        assertThat(FormView.titleText(new TextForm())).isNull();
        assertThat(FormView.titleKey(null)).isNull();
        assertThat(FormView.titleText(null)).isNull();
    }

    @Test
    void renderModelDefaultsToEnglishTexts() {
        assertThat(new FormRenderModel(null, "", List.of()).texts()).isEqualTo(FormTexts.DEFAULT);
        assertThat(new FormRenderModel(null, "", List.of(), List.of(), null, Map.of(), null).texts())
                .isEqualTo(FormTexts.DEFAULT);
    }
}
