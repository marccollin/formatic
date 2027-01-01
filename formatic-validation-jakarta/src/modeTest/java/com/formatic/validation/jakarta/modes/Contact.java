package com.formatic.validation.jakarta.modes;

import com.formatic.core.annotation.CheckboxInput;
import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.NumberInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.validation.jakarta.FormaticValidated;
import jakarta.validation.Valid;

/**
 * One form with every way of reaching a field: private with getter and setter, private with a
 * getter only, primitive, final, inherited, and nested.
 */
@FormaticValidated
public class Contact extends Base {
    @TextInput(required = true, maxLength = 20)
    private String name;

    @CheckboxInput
    private boolean callBack;

    @TextInput(required = true, maxLength = 40, displayCondition = "callBack")
    private String callBackTime;

    @NumberInput(min = 0, max = 9, displayCondition = "callBack")
    private int attempts;

    // A getter but no setter: readable, not writable in the COMPILED mode.
    @TextInput(maxLength = 5, displayCondition = "callBack")
    private String code;

    @TextInput(maxLength = 5, displayCondition = "callBack")
    private final String locked;

    @NestedForm
    @Valid
    private Billing billing = new Billing();

    public Contact() {
        this(null);
    }

    public Contact(String locked) {
        this.locked = locked;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isCallBack() { return callBack; }
    public void setCallBack(boolean callBack) { this.callBack = callBack; }
    public String getCallBackTime() { return callBackTime; }
    public void setCallBackTime(String callBackTime) { this.callBackTime = callBackTime; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public String getCode() { return code; }
    public String getLocked() { return locked; }
    public Billing getBilling() { return billing; }

    void code(String code) {
        this.code = code;
    }
}
