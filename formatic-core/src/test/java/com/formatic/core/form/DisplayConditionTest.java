package com.formatic.core.form;

import com.formatic.core.annotation.CheckboxInput;
import com.formatic.core.annotation.FileInput;
import com.formatic.core.annotation.FormInput;
import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.RadioInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.handler.CheckBoxHandler;
import com.formatic.core.annotation.handler.FileInputHandler;
import com.formatic.core.annotation.handler.RadioInputHandler;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class DisplayConditionTest {

    private final ReflectionFormFieldMetadataBuilder builder = new ReflectionFormFieldMetadataBuilder(List.of(
            new TextInputHandler(), new CheckBoxHandler(null), new RadioInputHandler(null), new FileInputHandler()));

    enum Kind { PERSON, COMPANY }

    @Test
    void parsesTheFourForms() {
        assertThat(DisplayConditionExpression.parse(" hasCompany ").expression()).isEqualTo("hasCompany");
        assertThat(DisplayConditionExpression.parse("! hasCompany").operator())
                .isEqualTo(DisplayConditionExpression.Operator.ABSENT);
        var equals = DisplayConditionExpression.parse("kind = COMPANY, NGO");
        assertThat(equals.operator()).isEqualTo(DisplayConditionExpression.Operator.EQUALS);
        assertThat(equals.values()).containsExactly("COMPANY", "NGO");
        assertThat(equals.expression()).isEqualTo("kind=COMPANY,NGO");
        assertThat(DisplayConditionExpression.parse("address.kind!=PERSON").expression()).isEqualTo("address.kind!=PERSON");
        assertThat(DisplayConditionExpression.parse("kind=COMPANY").withPrefix("billing.").expression())
                .isEqualTo("billing.kind=COMPANY");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "!kind=A", "kind=", "kind=A,,B", "kind==A", "1kind", "kind A", "kind=A;kind=B"})
    void rejectsMalformedExpressions(String expression) {
        assertThatIllegalArgumentException().isThrownBy(() -> DisplayConditionExpression.parse(expression));
    }

    @Test
    void matchesSubmittedValues() {
        assertThat(DisplayConditionExpression.parse("a").matches(List.of("x"))).isTrue();
        assertThat(DisplayConditionExpression.parse("a").matches(List.of())).isFalse();
        assertThat(DisplayConditionExpression.parse("!a").matches(List.of())).isTrue();
        assertThat(DisplayConditionExpression.parse("a=x,y").matches(List.of("z", "y"))).isTrue();
        assertThat(DisplayConditionExpression.parse("a=x,y").matches(List.of())).isFalse();
        assertThat(DisplayConditionExpression.parse("a!=x").matches(List.of("y"))).isTrue();
        assertThat(DisplayConditionExpression.parse("a!=x").matches(List.of())).isTrue();
        assertThat(DisplayConditionExpression.parse("a!=x").matches(List.of("x"))).isFalse();
    }

    @Test
    void convertsBoundValuesLikeTheBrowserSubmitsThem() {
        assertThat(DisplayConditionExpression.submittedValues(null)).isEmpty();
        assertThat(DisplayConditionExpression.submittedValues("")).isEmpty();
        assertThat(DisplayConditionExpression.submittedValues(false)).isEmpty();
        assertThat(DisplayConditionExpression.submittedValues(true)).containsExactly("true");
        assertThat(DisplayConditionExpression.submittedValues(Kind.COMPANY)).containsExactly("COMPANY");
        assertThat(DisplayConditionExpression.submittedValues(List.of("a", "b"))).containsExactly("a", "b");
        assertThat(DisplayConditionExpression.submittedValues(new String[]{"a"})).containsExactly("a");
        assertThat(DisplayConditionExpression.submittedValues(2.0)).containsExactly("2");
        assertThat(DisplayConditionExpression.submittedValues(new BigDecimal("2.50"))).containsExactly("2.5");
        assertThat(DisplayConditionExpression.submittedValues(7)).containsExactly("7");
    }

    static class Company {
        @CheckboxInput boolean hasCompany;
        @TextInput(required = true, displayCondition = "hasCompany") String companyName;
        @RadioInput(options = {"visa:Visa", "cash:Cash"}) String payment;
        @TextInput(required = true, minLength = 3, displayCondition = "payment=visa") String cardHolder;
        @TextInput(required = true, displayCondition = "cardHolder") String cardNumber;
    }

    static class Customer {
        @NestedForm Company company;
    }

    static class Unknown { @TextInput(displayCondition = "missing") String name; }
    static class Self { @TextInput(displayCondition = "name") String name; }
    static class FileController { @FileInput Object file; @TextInput(displayCondition = "file") String name; }
    static class Cycle { @TextInput(displayCondition = "b") String a; @TextInput(displayCondition = "a") String b; }
    static class Malformed { @TextInput String a; @TextInput(displayCondition = "a==b") String b; }

    @Test
    void storesTheCanonicalExpressionAndPrefixesItInNestedForms() {
        assertThat(builder.buildMetadata(Company.class)).extracting(FormFieldMetadata::getDisplayCondition)
                .containsExactly(null, "hasCompany", null, "payment=visa", "cardHolder");
        assertThat(builder.buildMetadata(Customer.class))
                .filteredOn(field -> field.getName().equals("company.cardHolder"))
                .singleElement().extracting(FormFieldMetadata::getDisplayCondition).isEqualTo("company.payment=visa");
    }

    @ParameterizedTest
    @ValueSource(classes = {Unknown.class, Self.class, FileController.class, Cycle.class, Malformed.class})
    void rejectsInvalidConditionsWhenMetadataIsBuilt(Class<?> type) {
        assertThatThrownBy(() -> builder.buildMetadata(type))
                .isInstanceOf(ConstraintValidationException.class)
                .hasMessageContaining("displayCondition");
    }

    @Test
    void serverValidationSkipsHiddenFieldsIncludingChains() {
        List<FormFieldMetadata> fields = builder.buildMetadata(Company.class);
        var validator = new FormValueValidator();

        assertThat(validator.validate(fields, Map.<String, Object>of("hasCompany", false, "payment", "cash")::get))
                .isEmpty();
        assertThat(validator.validate(fields, Map.<String, Object>of("hasCompany", true, "payment", "visa")::get))
                .extracting(FormValueViolation::path).containsExactly("companyName", "cardHolder");
        assertThat(validator.validate(fields, Map.<String, Object>of("hasCompany", true, "companyName", "ACME",
                "payment", "visa", "cardHolder", "Al")::get))
                .extracting(FormValueViolation::path, FormValueViolation::code)
                .containsExactly(tuple("cardHolder", "formatic.minLength"),
                        tuple("cardNumber", "formatic.required"));
        // cardNumber depends on cardHolder, which is hidden: cardNumber is hidden too, whatever was submitted.
        assertThat(FormDisplayConditions.visible(fields.get(4), fields,
                Map.<String, Object>of("payment", "cash", "cardHolder", "Al")::get)).isFalse();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @FormInput
    @interface CustomInput {}

    static class Custom { @CustomInput String value; @TextInput(displayCondition = "") String plain; }

    @Test
    void customInputAnnotationsWithoutTheAttributeHaveNoCondition() throws Exception {
        assertThat(FormDisplayConditions.resolve(Custom.class.getDeclaredField("value"), "", "Custom.value")).isNull();
        assertThat(FormDisplayConditions.resolve(Custom.class.getDeclaredField("plain"), "", "Custom.plain")).isNull();
    }
}
