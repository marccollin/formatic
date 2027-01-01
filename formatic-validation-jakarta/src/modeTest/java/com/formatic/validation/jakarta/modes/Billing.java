package com.formatic.validation.jakarta.modes;

import com.formatic.core.annotation.RadioInput;
import com.formatic.core.annotation.TextInput;

/** A nested form whose fields are package-private, so the compiled accessor reads them directly. */
public class Billing {
    @RadioInput(options = {"visa:Visa", "paypal:Paypal"})
    String paymentMethod;

    @TextInput(required = true, maxLength = 20, displayCondition = "paymentMethod=visa")
    String cardHolder;
}
