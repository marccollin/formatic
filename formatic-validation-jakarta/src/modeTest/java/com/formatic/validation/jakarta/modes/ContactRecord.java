package com.formatic.validation.jakarta.modes;

import com.formatic.core.annotation.CheckboxInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.validation.jakarta.FormaticValidated;

/** A record, read through its component accessors. */
@FormaticValidated
public record ContactRecord(@TextInput(required = true, maxLength = 20) String name,
                            @CheckboxInput boolean callBack,
                            @TextInput(maxLength = 40, displayCondition = "callBack") String callBackTime) {
}
