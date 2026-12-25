package com.formatic.render.thymeleaf;

import com.formatic.core.form.FieldIdStyle;
import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.form.FormFieldType;
import com.formatic.core.form.SelectRadioOption;
import com.formatic.render.FormLayout;
import com.formatic.render.FormRenderModel;
import com.formatic.render.FormTexts;
import com.formatic.render.FormTheme;
import com.formatic.render.RenderField;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class ThymeleafFormRendererTest {
    private static final String PREFIX = "templates/formatic/standalone/";

    @Test
    void usesMetadataDefaultsOnlyForUnboundControls() {
        var renderer = new ThymeleafFormRenderer(PREFIX + "form.html");
        var checkbox = new FormFieldMetadata("enabled", FormFieldType.CHECKBOX, "Enabled", 1);
        checkbox.setDefaultValue("true");
        var select = new FormFieldMetadata("choice", FormFieldType.SELECT, "Choice", 2);
        select.setOptions(List.of(new SelectRadioOption("first", "First"), new SelectRadioOption("second", "Second")));
        select.setDefaultValue("second");
        String initial = renderer.render(new FormRenderModel(null, "", List.of(
                new RenderField(checkbox), new RenderField(select))));
        assertThat(initial).containsPattern("checked(?:=\"checked\")?")
                .containsPattern("value=\"second\"\\s+selected");
        String bound = renderer.render(new FormRenderModel(null, "", List.of(
                new RenderField(checkbox, List.of("false"), List.of()),
                new RenderField(select, List.of("first"), List.of()))));
        assertThat(bound).doesNotContainPattern("checked(?:=\"checked\")?")
                .containsPattern("value=\"first\"\\s+selected")
                .doesNotContainPattern("value=\"second\"\\s+selected");
    }

    @Test
    void omitsAbsentConstraintsButPreservesExplicitZero() {
        var renderer = new ThymeleafFormRenderer(PREFIX + "form.html");
        var number = new FormFieldMetadata("amount", FormFieldType.NUMBER, "Amount", 1);
        var text = new FormFieldMetadata("name", FormFieldType.TEXT, "Name", 2);
        var form = new FormRenderModel(null, "", List.of(new RenderField(number), new RenderField(text)));
        assertThat(renderer.render(form)).doesNotContain(" min=", " max=", " step=", " minlength=", " maxlength=");

        number.setMin(0);
        number.setMax(0);
        number.setStep(1);
        text.setMinLength(2);
        text.setMaxLength(0);
        assertThat(renderer.render(form)).contains("min=\"0.0\"", "max=\"0.0\"", "step=\"1.0\"",
                "minlength=\"2\"", "maxlength=\"0\"");
    }

    @Test
    void rendersAllTypesAndEscapesValues() {
        var fields = Arrays.stream(FormFieldType.values()).map(type -> {
            var field = new FormFieldMetadata(type.name().toLowerCase(Locale.ROOT), type, "Test <label>", 0);
            field.setOptions(List.of(new SelectRadioOption("yes", "Yes")));
            return new RenderField(field, List.of("yes"), List.of());
        }).toList();
        String html = new ThymeleafFormRenderer(PREFIX + "form.html").render(
                new FormRenderModel("Title <test>", "/submit", fields));
        for (String type : List.of("text", "hidden", "email", "password", "tel", "number", "url",
                "file", "color", "date", "datetime-local", "time", "range", "radio", "checkbox")) {
            assertThat(html).contains("type=\"" + type + "\"");
        }
        assertThat(html).contains("Title &lt;test&gt;", "Test &lt;label&gt;", "<textarea", "<select",
                "enctype=\"multipart/form-data\"").doesNotContain("name=\"password\" value=", "name=\"file\" value=");
    }

    @ParameterizedTest
    @EnumSource(FormTheme.class)
    void rendersEachLayoutWithValuesAndErrors(FormTheme theme) {
        for (FormLayout layout : FormLayout.values()) {
            var field = new FormFieldMetadata("address.street", FormFieldType.TEXT, "Street", 0);
            field.setIdStyle(FieldIdStyle.SNAKE_CASE);
            field.setHelpText("Help & tips");
            String html = new ThymeleafFormRenderer(PREFIX, "form.html", theme, layout).render(
                    new FormRenderModel("Customer", "/customer", List.of(
                            new RenderField(field, List.of("<value>"), List.of("<error>"))),
                            List.of("Global <error>"), "Done", Map.of("_csrf", "abc&def")));
            assertThat(html).contains("name=\"address.street\"", "id=\"address_street\"", "&lt;value&gt;",
                    "&lt;error&gt;", "Global &lt;error&gt;", "Help &amp; tips", "abc&amp;def",
                    "aria-describedby=\"address_street-help address_street-errors\"");
            String expected = switch (theme) {
                case BOOTSTRAP -> layout == FormLayout.VERTICAL ? "row g-3" : "col-sm-2 col-form-label";
                case TAILWIND -> layout == FormLayout.VERTICAL ? "space-y-6" : "grid grid-cols-1 gap-6 md:grid-cols-2";
                case BULMA -> layout == FormLayout.VERTICAL ? "field" : "columns is-multiline";
            };
            assertThat(html).contains("class=\"" + expected + "\"");
        }
    }

    @Test
    void rendersBoundSelectionsAndOnlyEmitsMarkersForEnabledControls() {
        var choices = new FormFieldMetadata("choices", FormFieldType.SELECT, "Choices", 0);
        choices.setMultiple(true);
        var first = new SelectRadioOption("first", "First");
        first.setSelected(true);
        var second = new SelectRadioOption("second", "Second");
        choices.setOptions(List.of(first, second));
        var enabled = new FormFieldMetadata("enabled", FormFieldType.CHECKBOX, "Enabled", 0);
        var locked = new FormFieldMetadata("locked", FormFieldType.CHECKBOX, "Locked", 0);
        locked.setDisabled(true);
        String html = new ThymeleafFormRenderer(PREFIX + "form.html").render(new FormRenderModel(null, "", List.of(
                new RenderField(choices, List.of("second"), List.of()),
                new RenderField(enabled, List.of("false"), List.of()),
                new RenderField(locked, List.of("true"), List.of()))));
        assertThat(html).contains("name=\"_choices\"", "name=\"_enabled\"")
                .doesNotContain("name=\"_locked\"")
                .containsPattern("value=\"second\"\\s+selected")
                .doesNotContainPattern("value=\"first\"\\s+selected");
    }

    @Test
    void rendersAnExplicitCustomTemplate() {
        String html = new ThymeleafFormRenderer("custom/", "contact.html",
                FormTheme.BULMA, FormLayout.HORIZONTAL).render(new FormRenderModel("Custom <title>", "", List.of()));
        assertThat(html).contains("<h1>Custom &lt;title&gt;</h1>").doesNotContain("Submit");
    }

    @Test
    void requiresAnExistingExplicitTemplateAndRejectsExternalActions() {
        assertThatThrownBy(() -> new ThymeleafFormRenderer("missing.html")
                .render(new FormRenderModel(null, "", List.of()))).hasMessageContaining("missing.html");
        assertThatIllegalArgumentException().isThrownBy(() -> new ThymeleafFormRenderer(PREFIX + "form.html")
                .render(new FormRenderModel(null, "//example.com", List.of())));
    }

    @Test
    void rendersDependentSelectsWithParentsAndTheFilteringScriptOnlyWhenNeeded() {
        var renderer = new ThymeleafFormRenderer(PREFIX + "form.html");
        var province = new FormFieldMetadata("address.province", FormFieldType.SELECT, "Province", 1);
        province.setOptions(List.of(new SelectRadioOption("QC", "Quebec"), new SelectRadioOption("ON", "Ontario")));
        province.setRequired(true);
        var city = new FormFieldMetadata("address.city", FormFieldType.SELECT, "City", 2);
        city.setOptions(List.of(new SelectRadioOption("MTL", "Montreal", "QC"), new SelectRadioOption("TOR", "Toronto", "ON")));
        city.setRequired(true);
        city.setDependsOn("address.province");

        String html = renderer.render(new FormRenderModel(null, "", List.of(
                new RenderField(province, List.of("QC"), List.of()), new RenderField(city, List.of("MTL"), List.of()))));
        assertThat(html).contains("data-formatic-depends-on=\"address.province\"",
                        "data-formatic-parent=\"QC\"", "data-formatic-parent=\"ON\"",
                        "select[data-formatic-depends-on]", "<script>")
                .containsPattern("<select[^>]*name=\"address.city\"[^>]*>\\s*<option value=\"\">")
                .containsPattern("value=\"MTL\"[^>]*selected");
        assertThat(html.indexOf("<script>")).isGreaterThan(html.indexOf("name=\"address.city\""));

        city.setDependsOn(null);
        String independent = renderer.render(new FormRenderModel(null, "", List.of(
                new RenderField(province), new RenderField(city))));
        assertThat(independent).doesNotContain("data-formatic-depends-on", "data-formatic-parent", "<script");
    }

    @Test
    void rendersDisplayConditionsOnFieldWrappersAndTheScriptOnlyWhenNeeded() {
        var renderer = new ThymeleafFormRenderer(PREFIX + "form.html");
        var hasCompany = new FormFieldMetadata("hasCompany", FormFieldType.CHECKBOX, "Has company", 1);
        var company = new FormFieldMetadata("companyName", FormFieldType.TEXT, "Company", 2);
        company.setDisplayCondition("hasCompany");
        var payment = new FormFieldMetadata("payment", FormFieldType.RADIO, "Payment", 3);
        payment.setOptions(List.of(new SelectRadioOption("visa", "Visa"), new SelectRadioOption("cash", "Cash")));
        payment.setDisplayCondition("hasCompany");
        var token = new FormFieldMetadata("token", FormFieldType.HIDDEN, "Token", 4);
        token.setDisplayCondition("payment=visa");

        String html = renderer.render(new FormRenderModel(null, "", List.of(new RenderField(hasCompany),
                new RenderField(company), new RenderField(payment), new RenderField(token))));
        assertThat(html).containsPattern("<div[^>]*data-formatic-display-condition=\"hasCompany\"[^>]*>\\s*<label[^>]*for=\"companyName\"")
                .containsPattern("<fieldset[^>]*data-formatic-display-condition=\"hasCompany\"")
                .containsPattern("<input[^>]*type=\"hidden\"[^>]*data-formatic-display-condition=\"payment=visa\"|<input[^>]*data-formatic-display-condition=\"payment=visa\"[^>]*type=\"hidden\"")
                .contains("[data-formatic-display-condition]", "<script>");
        assertThat(html.indexOf("<script>")).isGreaterThan(html.indexOf("name=\"token\""));

        company.setDisplayCondition(null);
        payment.setDisplayCondition("");
        token.setDisplayCondition(null);
        assertThat(renderer.render(new FormRenderModel(null, "", List.of(new RenderField(hasCompany),
                new RenderField(company), new RenderField(payment), new RenderField(token)))))
                .doesNotContain("data-formatic-display-condition", "<script");
    }

    @Test
    void rendersLocalizedTemplateTextsAndEnglishDefaults() {
        var renderer = new ThymeleafFormRenderer(PREFIX + "form.html");
        var choice = new FormFieldMetadata("choice", FormFieldType.SELECT, "Choice", 1);
        choice.setOptions(List.of(new SelectRadioOption("a", "A")));

        String localized = renderer.render(new FormRenderModel(null, "", List.of(new RenderField(choice)),
                List.of(), null, Map.of(), new FormTexts("Envoyer <b>", "Choisir…")));
        assertThat(localized).containsPattern("type=\"submit\"[^>]*>Envoyer &lt;b&gt;</button>")
                .contains("<option value=\"\">Choisir…</option>")
                .doesNotContain("Submit", "Select…");

        String defaults = renderer.render(new FormRenderModel(null, "", List.of(new RenderField(choice))));
        assertThat(defaults).containsPattern("type=\"submit\"[^>]*>Submit</button>")
                .contains("<option value=\"\">Select…</option>");
    }

    @Test
    void rendersFieldGroupsAsFieldsetsWithEscapedLegends() {
        var renderer = new ThymeleafFormRenderer(PREFIX + "form.html");
        var name = new FormFieldMetadata("name", FormFieldType.TEXT, "Name", 1);
        var street = new FormFieldMetadata("address.street", FormFieldType.TEXT, "Street", 2);
        street.setGroup("address");
        street.setGroupLegend("Address <b>");
        var city = new FormFieldMetadata("address.city", FormFieldType.TEXT, "City", 3);
        city.setGroup("address");
        city.setGroupLegend("Address <b>");
        var note = new FormFieldMetadata("note", FormFieldType.TEXT, "Note", 4);
        note.setGroup("extra");

        String html = renderer.render(new FormRenderModel(null, "", List.of(new RenderField(name),
                new RenderField(street), new RenderField(city), new RenderField(note))));
        String compact = html.replaceAll(">\\s+<", "><");
        assertThat(compact)
                .containsOnlyOnce("<fieldset class=\"col-12\" data-formatic-group=\"address\"><legend class=\"fs-5\">Address &lt;b&gt;</legend><div class=\"row g-3\">")
                .containsOnlyOnce("<fieldset class=\"col-12\" data-formatic-group=\"extra\"><div class=\"row g-3\">")
                .doesNotContain("<legend class=\"fs-5\"></legend>");
        int open = compact.indexOf("data-formatic-group=\"address\"");
        int close = compact.indexOf("</fieldset>", open);
        assertThat(compact.indexOf("name=\"name\"")).isBetween(0, open);
        assertThat(compact.substring(open, close)).contains("name=\"address.street\"", "name=\"address.city\"")
                .doesNotContain("name=\"note\"");
    }
}
