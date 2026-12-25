package com.formatic.render.internal;

import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.form.FormFieldType;
import com.formatic.render.FormLayout;
import com.formatic.render.FormRenderModel;
import com.formatic.render.FormTheme;
import com.formatic.render.RenderField;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class FieldSectionTest {

    private static FormFieldMetadata field(String name, String group, String legend) {
        var field = new FormFieldMetadata(name, FormFieldType.TEXT, name, 0);
        field.setGroup(group);
        field.setGroupLegend(legend);
        return field;
    }

    @Test
    void cutsFieldsIntoGroupsAndUngroupedRuns() {
        var fields = List.of(field("a", null, null), field("b", null, null), field("c", "g1", "One"),
                field("d", "g1", "One"), field("e", "g2", null), field("f", null, null));
        assertThat(FormView.sections(fields))
                .extracting(FieldSection::group, FieldSection::legend, FieldSection::grouped,
                        section -> section.fields().stream().map(FormFieldMetadata::getName).toList())
                .containsExactly(
                        tuple(null, null, false, List.of("a", "b")),
                        tuple("g1", "One", true, List.of("c", "d")),
                        tuple("g2", null, true, List.of("e")),
                        tuple(null, null, false, List.of("f")));
        assertThat(FormView.sections(List.of())).isEmpty();
    }

    @Test
    void viewSectionsCarryTheFormTexts() {
        var form = new FormRenderModel(null, "", List.of(new RenderField(field("a", "g", null))));
        var sections = FormView.viewSections(form);
        assertThat(sections).singleElement().satisfies(section -> {
            assertThat(section.group()).isEqualTo("g");
            assertThat(section.fields()).singleElement()
                    .satisfies(view -> assertThat(view.texts()).isSameAs(form.texts()));
        });
    }

    @Test
    void groupStylesFollowTheParentGrid() {
        for (FormTheme theme : FormTheme.values()) {
            for (FormLayout layout : FormLayout.values()) {
                var style = new FormStyle(theme, layout);
                assertThat(style.groupClass()).isNotBlank();
                assertThat(style.groupLegendClass()).isNotBlank();
            }
        }
        assertThat(new FormStyle(FormTheme.BOOTSTRAP, FormLayout.VERTICAL).groupGrid()).isEqualTo("row g-3");
        assertThat(new FormStyle(FormTheme.BOOTSTRAP, FormLayout.HORIZONTAL).groupGrid()).isNull();
        assertThat(new FormStyle(FormTheme.TAILWIND, FormLayout.HORIZONTAL).groupGrid())
                .isEqualTo(new FormStyle(FormTheme.TAILWIND, FormLayout.HORIZONTAL).fieldsGrid());
        assertThat(new FormStyle(FormTheme.BULMA, FormLayout.HORIZONTAL).groupGrid())
                .isEqualTo(new FormStyle(FormTheme.BULMA, FormLayout.HORIZONTAL).fieldsGrid());
        assertThat(new FormStyle(FormTheme.TAILWIND, FormLayout.VERTICAL).groupGrid()).isNull();
        assertThat(new FormStyle(FormTheme.BULMA, FormLayout.VERTICAL).groupGrid()).isNull();
    }
}
