package com.formatic.example;

import com.formatic.core.form.SelectRadioOption;
import com.formatic.core.form.FormFieldType;
import com.formatic.core.form.FormFieldMetadata;
import org.junit.jupiter.params.provider.CsvSource;
import com.formatic.core.builder.BytecodeFormFieldMetadataBuilder;
import com.formatic.core.builder.CompileTimeFormFieldMetadataBuilder;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import com.formatic.core.annotation.handler.TextareaInputHandler;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.annotation.handler.DateInputHandler;
import com.formatic.core.annotation.handler.CheckBoxHandler;
import com.formatic.core.annotation.handler.ColorInputHandler;
import com.formatic.core.annotation.handler.DateTimeInputHandler;
import com.formatic.core.annotation.handler.TimeInputHandler;
import com.formatic.core.annotation.handler.RangeInputHandler;
import com.formatic.core.form.ConstraintValidationException;
import com.formatic.example.controller.FormaticController;
import com.formatic.example.controller.FormaticRestController;
import com.formatic.example.controller.UserFormController;
import com.formatic.example.dto.Editor;
import com.formatic.example.dto.User;
import com.formatic.example.service.EditorService;
import com.formatic.spring.config.FormaticSpringAutoConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest(classes = FormaticControllerIntegrationTest.TestApplication.class)
@AutoConfigureMockMvc
class FormaticControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReflectionFormFieldMetadataBuilder reflectionBuilder;

    @MockitoBean
    private BytecodeFormFieldMetadataBuilder bytecodeBuilder;

    @MockitoBean
    private CompileTimeFormFieldMetadataBuilder compileTimeBuilder;

    @BeforeEach
    void metadata() throws Exception {
        when(reflectionBuilder.buildMetadata(Editor.class)).thenReturn(List.of(
                new TextareaInputHandler().handle(Editor.class.getDeclaredField("comment")),
                new TextInputHandler().handle(Editor.class.getDeclaredField("codePostal")),
                new DateInputHandler().handle(Editor.class.getDeclaredField("birthDate")),
                new DateTimeInputHandler().handle(Editor.class.getDeclaredField("appointment")),
                new TimeInputHandler().handle(Editor.class.getDeclaredField("contactTime")),
                new RangeInputHandler().handle(Editor.class.getDeclaredField("satisfaction")),
                new CheckBoxHandler(null).handle(Editor.class.getDeclaredField("confidential")),
                new ColorInputHandler().handle(Editor.class.getDeclaredField("favoriteColor")),
                new ColorInputHandler().handle(Editor.class.getDeclaredField("overlayColor"))
        ));
    }

    @Test
    void postRedisplaysSubmittedValuesWithConfirmation() throws Exception {
        mockMvc.perform(post("/formfeeded")
                        .param("codePostal", "H2X 1Y4")
                        .param("comment", "Updated comment")
                        .param("birthDate", "2000-01-02")
                        .param("_confidential", "on")
                        .param("confidential", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("bootstrap/forms/vertical/form-base"))
                .andExpect(content().string(containsString("Form submitted successfully. This demo does not save changes.")))
                .andExpect(content().string(containsString("value=\"H2X 1Y4\"")))
                .andExpect(content().string(containsString(">Updated comment</textarea>")))
                .andExpect(content().string(containsString("value=\"2000-01-02\"")))
                .andExpect(content().string(containsString("checked=\"checked\"")));
    }

    @Test
    void legacyThymeleafViewLocalizesLabelsPerRequest() throws Exception {
        mockMvc.perform(get("/formfeeded").locale(Locale.FRENCH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Date de naissance")));
        mockMvc.perform(get("/formfeeded").locale(Locale.ENGLISH))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Birth date")));
    }

    @Test
    void postRedisplaysBindingErrorsWithoutConfirmation() throws Exception {
        mockMvc.perform(post("/formfeeded")
                        .param("codePostal", "H2X 1Y4")
                        .param("birthDate", "not-a-date"))
                .andExpect(status().isOk())
                .andExpect(view().name("bootstrap/forms/vertical/form-base"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.model()
                        .attributeHasFieldErrors("formData", "birthDate"))
                .andExpect(content().string(containsString("id=\"birthDate-errors\"")))
                .andExpect(content().string(containsString("aria-invalid=\"true\"")))
                .andExpect(content().string(containsString("value=\"H2X 1Y4\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Form submitted successfully"))));
    }

    @Test
    void prefilledFormUsesExistingVerticalTemplate() throws Exception {
        mockMvc.perform(get("/formfeeded"))
                .andExpect(status().isOk())
                .andExpect(view().name("bootstrap/forms/vertical/form-base"))
                .andExpect(content().string(containsString("name=\"comment\"")))
                .andExpect(content().string(containsString("value=\"J4J1T5\"")));
    }

    @ParameterizedTest
    @CsvSource({"BOOTSTRAP,VERTICAL", "BOOTSTRAP,HORIZONTAL", "BULMA,VERTICAL", "BULMA,HORIZONTAL",
            "TAILWIND,VERTICAL", "TAILWIND,HORIZONTAL"})
    void starterTemplatesLocalizeTheirOwnTexts(String cssLibrary, String layout) throws Exception {
        var province = new FormFieldMetadata("provinceState", FormFieldType.SELECT, "Province", 1);
        province.setOptions(List.of(new SelectRadioOption("QC", "Quebec")));
        when(reflectionBuilder.buildMetadata(Editor.class)).thenReturn(List.of(province));

        mockMvc.perform(get("/form").locale(Locale.FRENCH)
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", cssLibrary)
                        .param("form", layout)
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<html lang=\"fr\">")))
                .andExpect(content().string(containsString("<title>Editor</title>")))
                .andExpect(content().string(matchesPattern("(?s).*type=\"submit\"[^>]*>Envoyer</button>.*")))
                .andExpect(content().string(containsString("<option value=\"\">Sélectionnez…</option>")))
                .andExpect(content().string(not(containsString(">Submit<"))));

        mockMvc.perform(get("/form").locale(Locale.ENGLISH)
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", cssLibrary)
                        .param("form", layout)
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<html lang=\"en\">")))
                .andExpect(content().string(matchesPattern("(?s).*type=\"submit\"[^>]*>Submit</button>.*")))
                .andExpect(content().string(containsString("<option value=\"\">Select…</option>")));
    }

    @Test
    void hybridPageShowsTheFormNameAndLocalizedSubmit() throws Exception {
        mockMvc.perform(get("/formhybrid/1").locale(Locale.FRENCH)
                        .param("class", Editor.class.getName()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<title>Editor</title>")))
                .andExpect(content().string(containsString("<h2>Editor</h2>")))
                .andExpect(content().string(not(containsString("Editeur"))))
                .andExpect(content().string(matchesPattern("(?s).*type=\"submit\"[^>]*>Envoyer</button>.*")));
    }

    @ParameterizedTest
    @CsvSource({"BOOTSTRAP,VERTICAL", "BOOTSTRAP,HORIZONTAL", "BULMA,VERTICAL", "BULMA,HORIZONTAL",
            "TAILWIND,VERTICAL", "TAILWIND,HORIZONTAL"})
    void starterTemplatesRenderDependentSelects(String cssLibrary, String layout) throws Exception {
        var province = new FormFieldMetadata("provinceState", FormFieldType.SELECT, "Province", 1);
        province.setOptions(List.of(new SelectRadioOption("QC", "Quebec"), new SelectRadioOption("ON", "Ontario")));
        province.setRequired(true);
        var city = new FormFieldMetadata("city", FormFieldType.SELECT, "City", 2);
        city.setOptions(List.of(new SelectRadioOption("MTL", "Montreal", "QC"),
                new SelectRadioOption("TOR", "Toronto", "ON")));
        city.setRequired(true);
        city.setDependsOn("provinceState");
        when(reflectionBuilder.buildMetadata(Editor.class)).thenReturn(List.of(province, city));

        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", cssLibrary)
                        .param("form", layout)
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-formatic-depends-on=\"provinceState\"")))
                .andExpect(content().string(containsString("data-formatic-parent=\"QC\"")))
                .andExpect(content().string(containsString("data-formatic-parent=\"ON\"")))
                .andExpect(content().string(containsString("select[data-formatic-depends-on]")))
                .andExpect(content().string(matchesPattern(
                        "(?s).*name=\"city\"[^>]*>\\s*<option value=\"\">.*")));
    }

    @Test
    void starterTemplatesOmitTheScriptWithoutDependentSelects() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "BOOTSTRAP")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("data-formatic-depends-on"))))
                .andExpect(content().string(not(containsString("select[data-formatic-depends-on]"))));
    }

    @ParameterizedTest
    @CsvSource({"BOOTSTRAP,VERTICAL", "BOOTSTRAP,HORIZONTAL", "BULMA,VERTICAL", "BULMA,HORIZONTAL",
            "TAILWIND,VERTICAL", "TAILWIND,HORIZONTAL"})
    void starterTemplatesRenderDisplayConditions(String cssLibrary, String layout) throws Exception {
        var payment = new FormFieldMetadata("paymentMethod", FormFieldType.RADIO, "Payment", 1);
        payment.setOptions(List.of(new SelectRadioOption("visa", "Visa"), new SelectRadioOption("paypal", "Paypal")));
        var holder = new FormFieldMetadata("cardHolder", FormFieldType.TEXT, "Card holder", 2);
        holder.setDisplayCondition("paymentMethod=visa");
        when(reflectionBuilder.buildMetadata(Editor.class)).thenReturn(List.of(payment, holder));

        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", cssLibrary)
                        .param("form", layout)
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(matchesPattern(
                        "(?s).*data-formatic-display-condition=\"paymentMethod=visa\".*name=\"cardHolder\".*")))
                .andExpect(content().string(containsString("[data-formatic-display-condition]")));
    }

    @Test
    void starterTemplatesOmitTheConditionScriptWithoutConditions() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "BOOTSTRAP")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("data-formatic-display-condition"))))
                .andExpect(content().string(not(containsString("style=\"display: contents\""))));
    }

    @Test
    void bulmaRendersVerticalFormWithBulmaStyles() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "BULMA")
                        .param("form", "VERTICAL")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(view().name("bulma/forms/vertical/form-base"))
                .andExpect(content().string(containsString("class=\"input\"")))
                .andExpect(content().string(containsString("class=\"textarea\"")))
                .andExpect(content().string(containsString("class=\"button is-primary\"")))
                .andExpect(content().string(containsString("type=\"datetime-local\"")))
                .andExpect(content().string(containsString("type=\"time\"")))
                .andExpect(content().string(containsString("type=\"range\"")))
                .andExpect(content().string(containsString("name=\"comment\"")));
    }

    @Test
    void userFormControllerAppliesOuterCssClassToBootstrapWrappers() throws Exception {
        when(reflectionBuilder.buildMetadata(User.class)).thenReturn(List.of(
                new TextInputHandler().handle(User.class.getDeclaredField("firstName")),
                new TextInputHandler().handle(User.class.getDeclaredField("lastName")),
                new TextInputHandler().handle(User.class.getDeclaredField("address")),
                new DateInputHandler().handle(User.class.getDeclaredField("birthDate"))
        ));

        mockMvc.perform(get("/user-form"))
                .andExpect(status().isOk())
                .andExpect(view().name("bootstrap/forms/vertical/form-base"))
                .andExpect(content().string(containsString("class=\"col-md-4\"")));
    }

    @Test
    void bulmaHorizontalFormUsesResponsiveTwoColumnLayout() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "BULMA")
                        .param("form", "HORIZONTAL")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(view().name("bulma/forms/horizontal/form-base"))
                .andExpect(content().string(containsString("column is-half-desktop")))
                .andExpect(content().string(containsString("column is-full")))
                .andExpect(content().string(containsString("type=\"datetime-local\"")))
                .andExpect(content().string(containsString("type=\"time\"")))
                .andExpect(content().string(containsString("type=\"range\"")))
                .andExpect(content().string(containsString("type=\"color\"")))
                .andExpect(content().string(containsString("alpha=\"alpha\"")))
                .andExpect(content().string(containsString("name=\"comment\"")));
    }

    @Test
    void bootstrapHorizontalRendersOpaqueAndAlphaColorPickers() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "BOOTSTRAP")
                        .param("form", "HORIZONTAL")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(view().name("bootstrap/forms/horizontal/form-base"))
                .andExpect(content().string(containsString("id=\"favoriteColor\"")))
                .andExpect(content().string(containsString("value=\"#336699\"")))
                .andExpect(content().string(containsString("type=\"datetime-local\"")))
                .andExpect(content().string(containsString("value=\"2025-03-08T10:30\"")))
                .andExpect(content().string(containsString("type=\"time\"")))
                .andExpect(content().string(containsString("value=\"09:15\"")))
                .andExpect(content().string(containsString("type=\"range\"")))
                .andExpect(content().string(containsString("step=\"5.0\"")))
                .andExpect(content().string(containsString("alpha=\"alpha\"")))
                .andExpect(content().string(containsString("name=\"comment\"")));
    }

    @Test
    void tailwindVerticalRendersColorPicker() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "TAILWIND")
                        .param("form", "VERTICAL")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(view().name("tailwind/forms/vertical/form-base"))
                .andExpect(content().string(containsString("type=\"color\"")))
                .andExpect(content().string(containsString("type=\"datetime-local\"")))
                .andExpect(content().string(containsString("type=\"time\"")))
                .andExpect(content().string(containsString("type=\"range\"")))
                .andExpect(content().string(containsString("alpha=\"alpha\"")));
    }

    @Test
    void tailwindHorizontalRendersResponsiveTwoColumnForm() throws Exception {
        mockMvc.perform(get("/form")
                        .param("class", Editor.class.getName())
                        .param("cssLibrary", "TAILWIND")
                        .param("form", "HORIZONTAL")
                        .param("mode", "REFLECTION"))
                .andExpect(status().isOk())
                .andExpect(view().name("tailwind/forms/horizontal/form-base"))
                .andExpect(content().string(containsString("grid-cols-1 gap-6 md:grid-cols-2")))
                .andExpect(content().string(containsString("md:col-span-2")))
                .andExpect(content().string(containsString("type=\"color\"")))
                .andExpect(content().string(containsString("type=\"datetime-local\"")))
                .andExpect(content().string(containsString("alpha=\"alpha\"")))
                .andExpect(content().string(containsString("name=\"comment\"")));
    }

    @Test
    void hybridFormResolvesHorizontalFieldFragments() throws Exception {
        mockMvc.perform(get("/formhybrid/1")
                        .param("class", "com.formatic.example.dto.Editor"))
                .andExpect(status().isOk())
                .andExpect(view().name("bootstrap/forms/form-base-hybrid"))
                .andExpect(content().string(containsString("col-sm-10")))
                .andExpect(content().string(containsString("name=\"comment\"")))
                .andExpect(content().string(containsString("type=\"color\"")))
                .andExpect(content().string(containsString("value=\"#336699\"")))
                .andExpect(content().string(containsString("const editorId = 1;")));
    }

    @Test
    void hybridDataEndpointSuppliesEditorText() throws Exception {
        mockMvc.perform(get("/api/editors/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idEditeur").value(1))
                .andExpect(jsonPath("$.comment").value("Specializes in technical books and journals."));
    }

    static Stream<String> formModes() {
        return Stream.of("BYTECODE", "REFLECTION", "COMPILE_TIME_GENERATION");
    }

    @ParameterizedTest
    @MethodSource("formModes")
    void invalidConfigurationReturnsServerErrorForEveryBuilderMode(String mode) throws Exception {
        ConstraintValidationException failure = new ConstraintValidationException("Editor.score: step invalid; received 0");
        switch (mode) {
            case "BYTECODE" -> doThrow(failure).when(bytecodeBuilder).buildMetadata(Editor.class);
            case "REFLECTION" -> doThrow(failure).when(reflectionBuilder).buildMetadata(Editor.class);
            case "COMPILE_TIME_GENERATION" -> doThrow(failure).when(compileTimeBuilder).buildMetadata(Editor.class);
            default -> throw new IllegalArgumentException(mode);
        }

        mockMvc.perform(get("/form").param("class", Editor.class.getName())
                        .param("cssLibrary", "BOOTSTRAP").param("mode", mode))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Unable to generate the form because its configuration is invalid."));
    }

    @Test
    void invalidConfigurationReturnsServerErrorForPrefilledAndHybridForms() throws Exception {
        doThrow(new ConstraintValidationException("Editor.score: step invalid; received 0"))
                .when(reflectionBuilder).buildMetadata(Editor.class);

        mockMvc.perform(get("/formfeeded"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Unable to generate the form because its configuration is invalid."));
        mockMvc.perform(get("/formhybrid/1").param("class", Editor.class.getName()))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Unable to generate the form because its configuration is invalid."));
        mockMvc.perform(post("/formfeeded"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Unable to generate the form because its configuration is invalid."));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = FormaticSpringAutoConfiguration.class)
    @Import({FormaticController.class, UserFormController.class, FormaticRestController.class, EditorService.class})
    static class TestApplication {
    }
}
