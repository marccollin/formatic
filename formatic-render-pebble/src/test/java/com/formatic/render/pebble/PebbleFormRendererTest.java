package com.formatic.render.pebble;

import com.formatic.core.form.FieldIdStyle;
import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.form.FormFieldType;
import com.formatic.core.form.SelectRadioOption;
import com.formatic.render.FormRenderModel;
import com.formatic.render.FormTexts;
import com.formatic.render.FormLayout;
import com.formatic.render.FormTheme;
import com.formatic.render.FormRenderer;
import com.formatic.render.RenderField;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PebbleFormRendererTest {
    private final FormRenderer renderer = new PebbleFormRenderer("formatic/pebble/form.peb");

    @Test
    void usesMetadataDefaultsOnlyForUnboundControls() {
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
    void loadsAnApplicationTemplateFromTheConfiguredFolder() {
        var renderer = new PebbleFormRenderer("example/forms/", "contact.peb",
                FormTheme.BOOTSTRAP, FormLayout.VERTICAL);
        assertThat(renderer.render(new FormRenderModel("Contact <form>", "/contact", List.of())))
                .contains("<h1>Contact &lt;form&gt;</h1>", "action=\"/contact\"")
                .doesNotContain("Submit");
    }

    @Test
    void missingExplicitTemplateDoesNotFallBack() {
        assertThatThrownBy(() -> new PebbleFormRenderer("example/forms/missing.peb"))
                .hasMessageContaining("example/forms/missing.peb");
    }

    @Test
    void rendersAllControlTypesWithoutRedisplayingSensitiveValues() {
        var fields = Arrays.stream(FormFieldType.values()).map(type -> {
            var field = field(type, type.name().toLowerCase(Locale.ROOT));
            field.setOptions(List.of(new SelectRadioOption("yes", "Yes")));
            return new RenderField(field, List.of("yes"), List.of());
        }).toList();
        String html = renderer.render(new FormRenderModel("Controls", "/controls", fields));
        for (String type : List.of("text", "hidden", "email", "password", "tel", "number", "url",
                "file", "color", "date", "datetime-local", "time", "range", "radio", "checkbox")) {
            assertThat(html).contains("type=\"" + type + "\"");
        }
        assertThat(html).contains("<textarea", "<select", "id=\"label\"", "name=\"auto\"",
                "action=\"/controls\"", "enctype=\"multipart/form-data\"")
                .doesNotContain("name=\"password\" value=", "name=\"file\" value=");
    }

    @Test
    void escapesTextAndAttributesAndLinksErrorsToTheNestedInput() {
        var street = field(FormFieldType.TEXT, "address.street");
        street.setIdStyle(FieldIdStyle.SNAKE_CASE);
        street.setLabel("Street <name>");
        street.setHelpText("Help & tips");
        street.setOuterCssClass("col-md-6");
        street.setMaxLength(80);
        String html = renderer.render(new FormRenderModel("Address <form>", "/address?a=1&b=2",
                List.of(new RenderField(street, List.of("\"Home\""), List.of("Invalid <street>"))),
                List.of("Form <error>"), "Done <message>", Map.of("_csrf", "abc&def")));
        assertThat(html).contains("name=\"address.street\"", "id=\"address_street\"", "for=\"address_street\"",
                "class=\"col-md-6\"", "maxlength=\"80\"", "aria-invalid=\"true\"",
                "aria-describedby=\"address_street-help address_street-errors\"",
                "Address &lt;form&gt;", "Street &lt;name&gt;", "Help &amp; tips", "Invalid &lt;street&gt;",
                "Form &lt;error&gt;", "Done &lt;message&gt;", "name=\"_csrf\" value=\"abc&amp;def\"",
                "action=\"/address?a=1&amp;b=2\"")
                .doesNotContain("Invalid <street>", "multipart/form-data", "value=\"\"Home\"\"");
    }

    @Test
    void overridesDefaultSelectionsAndOnlyEmitsMarkersForEnabledControls() {
        var enabled = field(FormFieldType.CHECKBOX, "enabled");
        var locked = field(FormFieldType.CHECKBOX, "locked");
        locked.setDisabled(true);
        var choices = field(FormFieldType.SELECT, "choices");
        choices.setMultiple(true);
        var first = new SelectRadioOption("first", "First");
        first.setSelected(true);
        var second = new SelectRadioOption("second", "Second");
        choices.setOptions(List.of(first, second));
        String html = renderer.render(new FormRenderModel(null, "", List.of(
                new RenderField(enabled, List.of("false"), List.of()),
                new RenderField(locked, List.of("true"), List.of()),
                new RenderField(choices, List.of("second"), List.of()))));
        assertThat(html).contains("action=\"\"", "name=\"_enabled\"", "name=\"_choices\"")
                .doesNotContain("name=\"_locked\"")
                .containsPattern("value=\"second\"\\s+selected")
                .doesNotContainPattern("value=\"first\"\\s+selected");
    }

    @Test
    void rejectsActionsOutsideTheApplication() {
        for (String action : List.of("https://example.com", "//example.com", "javascript:alert(1)")) {
            assertThatIllegalArgumentException().isThrownBy(() ->
                    renderer.render(new FormRenderModel(null, action, List.of())));
        }
    }

    private static FormFieldMetadata field(FormFieldType type, String name) {
        return new FormFieldMetadata(name, type, name, 0);
    }

    @Test
    void rendersDependentSelectsWithParentsAndTheFilteringScriptOnlyWhenNeeded() {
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
