package com.formatic.spring.config;

import com.formatic.core.access.FormaticMode;
import com.formatic.core.form.FieldIdStyle;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Objects;

@ConfigurationProperties(prefix = "formatic")
public class FormaticProperties {
    /**
     * How Formatic reads form classes: the builder injected as {@code FormFieldMetadataBuilder},
     * and how validation reads and writes field values.
     */
    private FormaticMode mode = FormaticMode.BYTECODE;
    private final Nested nested = new Nested();
    private final TemplateFolder jte = new TemplateFolder();
    private final TemplateFolder pebble = new TemplateFolder();
    private final TemplateFolder thymeleaf = new TemplateFolder();

    public FormaticMode getMode() {
        return mode;
    }

    public void setMode(FormaticMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    public Nested getNested() {
        return nested;
    }

    public TemplateFolder getJte() {
        return jte;
    }

    public TemplateFolder getPebble() {
        return pebble;
    }

    public TemplateFolder getThymeleaf() {
        return thymeleaf;
    }

    public static class TemplateFolder {
        /** Relative template folder; empty means the template loader's root. */
        private String templatePrefix = "";

        public String getTemplatePrefix() {
            return templatePrefix;
        }

        public void setTemplatePrefix(String templatePrefix) {
            this.templatePrefix = templatePrefix;
        }
    }

    public static class Nested {
        /** HTML ID format; submitted field names always use dotted Spring binding paths. */
        private FieldIdStyle idStyle = FieldIdStyle.DOT;

        public FieldIdStyle getIdStyle() {
            return idStyle;
        }

        public void setIdStyle(FieldIdStyle idStyle) {
            this.idStyle = Objects.requireNonNull(idStyle, "idStyle");
        }
    }
}
