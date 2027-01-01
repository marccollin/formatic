package com.formatic.core.access;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class FieldValueAccessorsTest {
    static class Base {
        private String inherited = "base";
    }

    static class Contact extends Base {
        private static String ignored;
        private String name = "Alice";
        private int attempts = 3;
        private boolean callBack;
        private List<String> tags = List.of("a");
        private final String id = "42";
    }

    record Immutable(String name, long count) {
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        return type.getDeclaredField(name);
    }

    @Test
    void readsAndWritesPrivateFieldsThroughGeneratedClasses() throws Exception {
        var contact = new Contact();
        FieldValueAccessor name = FieldValueAccessors.of(field(Contact.class, "name"));
        assertThat(name.generated()).isTrue();
        assertThat(name.writable()).isTrue();
        assertThat(name.get(contact)).isEqualTo("Alice");
        name.set(contact, "Bob");
        assertThat(contact.name).isEqualTo("Bob");
        name.set(contact, null);
        assertThat(contact.name).isNull();

        FieldValueAccessor tags = FieldValueAccessors.of(field(Contact.class, "tags"));
        tags.set(contact, List.of("x", "y"));
        assertThat(tags.get(contact)).isEqualTo(List.of("x", "y"));
    }

    @Test
    void boxesAndUnboxesPrimitiveFields() throws Exception {
        var contact = new Contact();
        FieldValueAccessor attempts = FieldValueAccessors.of(field(Contact.class, "attempts"));
        FieldValueAccessor callBack = FieldValueAccessors.of(field(Contact.class, "callBack"));
        assertThat(attempts.get(contact)).isEqualTo(3);
        attempts.set(contact, 0);
        callBack.set(contact, true);
        assertThat(contact.attempts).isZero();
        assertThat(contact.callBack).isTrue();
        assertThat(callBack.get(contact)).isEqualTo(Boolean.TRUE);
    }

    @Test
    void readsInheritedPrivateFieldsAsNestmatesOfTheirDeclaringClass() throws Exception {
        var contact = new Contact();
        FieldValueAccessor inherited = FieldValueAccessors.of(field(Base.class, "inherited"));
        assertThat(inherited.generated()).isTrue();
        assertThat(inherited.get(contact)).isEqualTo("base");
        inherited.set(contact, "changed");
        assertThat(((Base) contact).inherited).isEqualTo("changed");
    }

    @Test
    void readsButRefusesToWriteFinalFieldsAndRecordComponents() throws Exception {
        var contact = new Contact();
        FieldValueAccessor id = FieldValueAccessors.of(field(Contact.class, "id"));
        assertThat(id.generated()).isTrue();
        assertThat(id.writable()).isFalse();
        assertThat(id.get(contact)).isEqualTo("42");
        assertThatIllegalStateException().isThrownBy(() -> id.set(contact, "43"))
                .withMessage("Contact.id: cannot write a final field");
        assertThat(contact.id).isEqualTo("42");

        var record = new Immutable("Alice", 7L);
        FieldValueAccessor count = FieldValueAccessors.of(field(Immutable.class, "count"));
        assertThat(count.get(record)).isEqualTo(7L);
        assertThat(count.writable()).isFalse();
        assertThatIllegalStateException().isThrownBy(() -> count.set(record, 8L));
    }

    @Test
    void cachesOneAccessorPerFieldAndRejectsStaticFields() throws Exception {
        assertThat(FieldValueAccessors.of(field(Contact.class, "name")))
                .isSameAs(FieldValueAccessors.of(field(Contact.class, "name")));
        assertThatIllegalArgumentException().isThrownBy(() -> FieldValueAccessors.of(field(Contact.class, "ignored")));
    }

    @Test
    void reflectiveFallbackBehavesTheSame() throws Exception {
        Field name = field(Contact.class, "name");
        name.setAccessible(true);
        var fallback = new ReflectiveFieldValueAccessor(name);
        var contact = new Contact();
        assertThat(fallback.generated()).isFalse();
        assertThat(fallback.get(contact)).isEqualTo("Alice");
        fallback.set(contact, "Carol");
        assertThat(contact.name).isEqualTo("Carol");

        Field id = field(Contact.class, "id");
        id.setAccessible(true);
        assertThatIllegalStateException().isThrownBy(() -> new ReflectiveFieldValueAccessor(id).set(contact, "x"))
                .withMessage("Contact.id: cannot write a final field");
    }
}
