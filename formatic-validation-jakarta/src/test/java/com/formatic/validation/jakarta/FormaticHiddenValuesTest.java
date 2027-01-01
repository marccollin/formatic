package com.formatic.validation.jakarta;

import com.formatic.core.annotation.CheckboxInput;
import com.formatic.core.annotation.HiddenInput;
import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.NumberInput;
import com.formatic.core.annotation.RadioInput;
import com.formatic.core.annotation.TextInput;
import jakarta.validation.Valid;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class FormaticHiddenValuesTest {
    @FormaticValidated
    static class Contact {
        @HiddenInput private String id = "42";
        @CheckboxInput private boolean callBack;
        @TextInput(required = true, maxLength = 40, displayCondition = "callBack") private String callBackTime;
        @NumberInput(displayCondition = "callBack") private int attempts;
        @NestedForm @Valid private Billing billing = new Billing();
    }

    static class Billing {
        @RadioInput(options = {"visa:Visa", "paypal:Paypal"}) private String paymentMethod;
        @TextInput(displayCondition = "paymentMethod=visa") private String cardHolder;
        // Chained: hidden whenever cardHolder is hidden.
        @TextInput(displayCondition = "cardHolder") private String cardNote;
    }

    @FormaticValidated
    static class FinalField {
        @CheckboxInput private boolean callBack;
        @TextInput(displayCondition = "callBack") private final String callBackTime;

        FinalField(String callBackTime) {
            this.callBackTime = callBackTime;
        }
    }

    @FormaticValidated
    record Immutable(@CheckboxInput boolean callBack,
                     @TextInput(displayCondition = "callBack") String callBackTime) {
    }

    @Test
    void finalFieldsOfOrdinaryClassesAreNotChangedEither() {
        var form = new FinalField("forged");
        assertThat(FormaticHiddenValues.find(form)).containsExactly("callBackTime");
        assertThatIllegalStateException().isThrownBy(() -> FormaticHiddenValues.clear(form))
                .withMessageContaining("callBackTime").withMessageContaining("final");
        assertThat(form.callBackTime).isEqualTo("forged");
    }

    @Test
    void findsAndClearsForgedValuesOfHiddenFieldsOnly() {
        var form = new Contact();
        form.callBackTime = "x".repeat(10_000);
        form.attempts = 5;
        form.billing.paymentMethod = "paypal";
        form.billing.cardHolder = "Mallory";
        form.billing.cardNote = "note";

        assertThat(FormaticHiddenValues.find(form))
                .containsExactly("callBackTime", "attempts", "billing.cardHolder", "billing.cardNote");
        assertThat(form.callBackTime).hasSize(10_000);

        assertThat(FormaticHiddenValues.clear(form))
                .containsExactly("callBackTime", "attempts", "billing.cardHolder", "billing.cardNote");
        assertThat(form.callBackTime).isNull();
        assertThat(form.attempts).isZero();
        assertThat(form.billing.cardHolder).isNull();
        assertThat(form.billing.cardNote).isNull();
        // Visible fields and @HiddenInput keep their values.
        assertThat(form.id).isEqualTo("42");
        assertThat(form.billing.paymentMethod).isEqualTo("paypal");
        assertThat(FormaticHiddenValues.find(form)).isEmpty();
    }

    @Test
    void shownFieldsAndEmptyHiddenFieldsAreLeftAlone() {
        var form = new Contact();
        form.callBack = true;
        form.callBackTime = "After 5 pm";
        form.attempts = 2;
        form.billing.paymentMethod = "visa";
        form.billing.cardHolder = "Alice";
        assertThat(FormaticHiddenValues.clear(form)).isEmpty();
        assertThat(form.callBackTime).isEqualTo("After 5 pm");
        assertThat(form.billing.cardHolder).isEqualTo("Alice");

        var empty = new Contact();
        empty.callBackTime = "";
        empty.billing = null;
        assertThat(FormaticHiddenValues.find(empty)).isEmpty();
        assertThat(FormaticHiddenValues.clear(empty)).isEmpty();
    }

    @Test
    void immutableFormsCanBeCheckedButNotCleared() {
        var form = new Immutable(false, "forged");
        assertThat(FormaticHiddenValues.find(form)).containsExactly("callBackTime");
        assertThatIllegalStateException().isThrownBy(() -> FormaticHiddenValues.clear(form))
                .withMessageContaining("callBackTime").withMessageContaining("find");
        assertThat(FormaticHiddenValues.find(new Immutable(true, "forged"))).isEmpty();
        assertThat(FormaticHiddenValues.find(new Immutable(false, null))).isEmpty();
    }
}
