package com.formatic.example;

import com.formatic.core.annotation.handler.CheckBoxHandler;
import com.formatic.core.annotation.handler.EmailInputHandler;
import com.formatic.core.annotation.handler.PhoneInputHandler;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import com.formatic.core.form.FieldIdStyle;
import com.formatic.example.controller.ValidatedContactController;
import com.formatic.spring.config.FormaticProperties;
import com.formatic.spring.config.FormaticSpringAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Locale;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = ValidatedContactControllerIntegrationTest.TestApplication.class,
        properties = "formatic.thymeleaf.template-prefix=templates/formatic/standalone/")
@AutoConfigureMockMvc
class ValidatedContactControllerIntegrationTest {
    @Autowired MockMvc mvc;

    @Test
    void showsTheFormWithAContextRelativeAction() throws Exception {
        mvc.perform(get("/demo/validated-contact").contextPath("/demo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/demo/validated-contact\"")))
                .andExpect(content().string(containsString("name=\"name\"")))
                .andExpect(content().string(containsString("name=\"email\"")))
                .andExpect(content().string(containsString("name=\"phone\"")));
    }

    @Test
    void invalidHtmlRendersFieldErrorsAndRetainsSubmittedValues() throws Exception {
        mvc.perform(post("/validated-contact").param("name", "A").param("email", "invalid")
                        .param("phone", "+33 1 23 45 67 89"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Your name must have 2 to 80 characters.")))
                .andExpect(content().string(containsString("Must be a valid email address.")))
                .andExpect(content().string(containsString("value=\"+33 1 23 45 67 89\"")))
                .andExpect(content().string(not(containsString("Contact received"))));
        mvc.perform(post("/validated-contact").param("name", "").param("email", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Please enter your name.")))
                .andExpect(content().string(containsString("A value is required.")));
    }

    @Test
    void validHtmlDisplaysSuccess() throws Exception {
        mvc.perform(post("/validated-contact").param("name", "Alice").param("email", "alice@example.com")
                        .param("phone", "+33 1 23 45 67 89"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contact received (not saved).")));
    }

    @Test
    void exportsTheRjsfDefinitionWithLocalizedTextsAndTheConditionalField() throws Exception {
        mvc.perform(get("/api/forms/validated-contact/rjsf").locale(Locale.FRENCH))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.schema.title").value("Validated contact"))
                .andExpect(jsonPath("$.schema.properties.name.minLength").value(2))
                .andExpect(jsonPath("$.schema.properties.email.format").value("email"))
                .andExpect(jsonPath("$.schema.required[0]").value("name"))
                //"Best time to call" exists and is required only while "Call me back" is checked.
                .andExpect(jsonPath("$.schema.properties.callBackTime").doesNotExist())
                .andExpect(jsonPath("$.schema.allOf[0].then.properties.callBackTime.type").value("string"))
                .andExpect(jsonPath("$.uiSchema['ui:order'][4]").value("callBackTime"))
                .andExpect(jsonPath("$.uiSchema['ui:submitButtonOptions'].submitText").value("Envoyer"));
        mvc.perform(get("/api/forms/validated-contact/rjsf").locale(Locale.ENGLISH))
                .andExpect(jsonPath("$.uiSchema['ui:submitButtonOptions'].submitText").value("Submit"));
    }

    @Test
    void servesTheRjsfDemoPage() throws Exception {
        mvc.perform(get("/rjsf-contact.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("api/forms/validated-contact/rjsf")))
                .andExpect(content().string(containsString("api/validated-contact")))
                .andExpect(content().string(containsString("@rjsf/core@5.24.13")))
                .andExpect(content().string(containsString("customizeValidator({AjvClass: Ajv2020})")));
    }

    @Test
    void jsonReturnsFieldErrorsAndAcceptsValidValues() throws Exception {
        mvc.perform(post("/api/validated-contact").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"A","email":"invalid","phone":"+33 1 23 45 67 89"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.accepted").value(false))
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message")
                        .value(contains("Your name must have 2 to 80 characters.")))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].message")
                        .value(contains("Must be a valid email address.")));
        mvc.perform(post("/api/validated-contact").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alice","email":"alice@example.com","phone":"+33 1 23 45 67 89"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true))
                .andExpect(jsonPath("$.errors").isEmpty());
    }

    @Test
    void ruleSpecificMessageKeysAreResolvedFromTheApplicationMessagesPerLocale() throws Exception {
        mvc.perform(post("/validated-contact").locale(Locale.FRENCH).param("name", "").param("email", "a@b.c"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Veuillez entrer votre nom.")))
                .andExpect(content().string(not(containsString("{contact.name.required}"))));
        mvc.perform(post("/api/validated-contact").locale(Locale.FRENCH).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"A","email":"a@b.c"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message")
                        .value(contains("Votre nom doit compter de 2 à 80 caractères.")));
        mvc.perform(post("/api/validated-contact").locale(Locale.ENGLISH).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"a@b.c"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'name')].message")
                        .value(contains("Please enter your name.")));
    }

    @Test
    void forgedValueOfAConditionallyHiddenFieldIsDropped() throws Exception {
        // "Call me back" is unchecked, so a browser would not send "Best time to call".
        mvc.perform(post("/validated-contact").param("name", "Alice").param("email", "alice@example.com")
                        .param("callBackTime", "FORGED-VALUE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contact received (not saved).")))
                .andExpect(content().string(not(containsString("FORGED-VALUE"))));
    }

    @Test
    void conditionalFieldIsRenderedWithItsConditionAndValidatedOnlyWhenShown() throws Exception {
        mvc.perform(get("/validated-contact"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-formatic-display-condition=\"callBack\"")))
                .andExpect(content().string(containsString("[data-formatic-display-condition]")));
        // Hidden (callBack unchecked): the required "best time" field is not checked.
        mvc.perform(post("/api/validated-contact").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alice","email":"alice@example.com","callBack":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accepted").value(true));
        // Shown (callBack checked): it is required and its length is checked.
        mvc.perform(post("/api/validated-contact").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Alice","email":"alice@example.com","callBack":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'callBackTime')].message")
                        .value(contains("A value is required.")));
        mvc.perform(post("/validated-contact").param("name", "Alice").param("email", "alice@example.com")
                        .param("callBack", "true").param("callBackTime", "After 5 pm"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Contact received (not saved).")));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = FormaticSpringAutoConfiguration.class)
    @EnableConfigurationProperties(FormaticProperties.class)
    @Import(ValidatedContactController.class)
    static class TestApplication {
        @Bean
        ReflectionFormFieldMetadataBuilder metadataBuilder() {
            return new ReflectionFormFieldMetadataBuilder(
                    List.of(new TextInputHandler(), new EmailInputHandler(), new PhoneInputHandler(), new CheckBoxHandler(null)),
                    FieldIdStyle.SNAKE_CASE);
        }
    }
}
