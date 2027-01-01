package com.formatic.validation.jakarta.modes;

import com.formatic.core.annotation.TextInput;

/** A superclass whose private field is read through its getter, or by reflection. */
public class Base {
    @TextInput(maxLength = 10)
    private String reference;

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }
}
