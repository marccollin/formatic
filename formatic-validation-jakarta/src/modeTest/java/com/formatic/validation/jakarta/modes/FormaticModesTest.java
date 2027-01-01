package com.formatic.validation.jakarta.modes;

import com.formatic.core.access.FieldValueAccessor;
import com.formatic.core.access.FieldValueAccessors;
import com.formatic.core.access.FormaticMode;
import com.formatic.validation.jakarta.FormaticHiddenValues;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class FormaticModesTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @AfterEach
    void restoreTheDefaultMode() {
        FieldValueAccessors.mode(FormaticMode.BYTECODE);
    }

    private Set<String> violations(Object form) {
        return validator.validate(form).stream().map(ConstraintViolation::getPropertyPath).map(Object::toString)
                .collect(Collectors.toSet());
    }

    @ParameterizedTest
    @EnumSource(FormaticMode.class)
    void everyModeValidatesTheSameWay(FormaticMode mode) {
        FieldValueAccessors.mode(mode);
        var contact = new Contact("toolong");
        contact.setReference("x".repeat(11));
        contact.setCallBack(true);
        contact.setAttempts(12);
        contact.code("123456");
        contact.getBilling().paymentMethod = "visa";
        assertThat(violations(contact)).containsExactlyInAnyOrder(
                "name", "callBackTime", "attempts", "code", "locked", "billing.cardHolder", "reference");

        var valid = new Contact("ok");
        valid.setName("Alice");
        valid.getBilling().paymentMethod = "paypal";
        assertThat(violations(valid)).isEmpty();

        assertThat(violations(new ContactRecord(null, false, "x".repeat(50)))).containsExactly("name");
        assertThat(violations(new ContactRecord("Alice", true, "x".repeat(50)))).containsExactly("callBackTime");
    }

    @ParameterizedTest
    @EnumSource(FormaticMode.class)
    void everyModeFindsAndClearsForgedHiddenValues(FormaticMode mode) {
        FieldValueAccessors.mode(mode);
        var contact = new Contact();
        contact.setName("Alice");
        contact.setCallBackTime("forged");
        contact.setAttempts(5);
        contact.getBilling().paymentMethod = "paypal";
        contact.getBilling().cardHolder = "Mallory";

        assertThat(FormaticHiddenValues.clear(contact))
                .containsExactly("callBackTime", "attempts", "billing.cardHolder");
        assertThat(contact.getCallBackTime()).isNull();
        assertThat(contact.getAttempts()).isZero();
        assertThat(contact.getBilling().cardHolder).isNull();
        assertThat(contact.getName()).isEqualTo("Alice");

        var locked = new Contact("forged");
        assertThat(FormaticHiddenValues.find(locked)).containsExactly("locked");
        assertThatIllegalStateException().isThrownBy(() -> FormaticHiddenValues.clear(locked));
        assertThat(locked.getLocked()).isEqualTo("forged");
    }

    @ParameterizedTest
    @EnumSource(FormaticMode.class)
    void eachModeUsesItsOwnAccessors(FormaticMode mode) throws Exception {
        FieldValueAccessor name = FieldValueAccessors.of(Contact.class.getDeclaredField("name"), mode);
        FieldValueAccessor code = FieldValueAccessors.of(Contact.class.getDeclaredField("code"), mode);
        FieldValueAccessor holder = FieldValueAccessors.of(Billing.class.getDeclaredField("cardHolder"), mode);
        FieldValueAccessor component = FieldValueAccessors.of(ContactRecord.class.getDeclaredField("name"), mode);
        assertThat(name.generated()).isEqualTo(mode != FormaticMode.REFLECTION);
        assertThat(holder.generated()).isEqualTo(mode != FormaticMode.REFLECTION);
        assertThat(component.generated()).isEqualTo(mode != FormaticMode.REFLECTION);
        assertThat(component.get(new ContactRecord("Alice", false, null))).isEqualTo("Alice");
        // The compiled accessor has a getter but no setter for code; the others write the field.
        assertThat(code.writable()).isEqualTo(mode != FormaticMode.COMPILED);
        assertThat(code.get(new Contact() {{ code("abc"); }})).isEqualTo("abc");
    }
}
