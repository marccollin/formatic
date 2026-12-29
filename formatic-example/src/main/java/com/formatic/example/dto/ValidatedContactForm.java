package com.formatic.example.dto;

import com.formatic.core.annotation.CheckboxInput;
import com.formatic.core.annotation.EmailInput;
import com.formatic.core.annotation.PhoneInput;
import com.formatic.core.annotation.TextInput;
import com.formatic.validation.jakarta.FormaticValidated;

@FormaticValidated
public class ValidatedContactForm {
    @TextInput(label = "Name", required = true, minLength = 2, maxLength = 80,
            requiredMessage = "#{contact.name.required}", lengthMessage = "#{contact.name.length}")
    private String name;

    @EmailInput(label = "Email", required = true)
    private String email;

    @PhoneInput(label = "Phone (optional)", maxLength = 40)
    private String phone;

    @CheckboxInput(label = "Call me back")
    private boolean callBack;

    //Shown, submitted and validated only while "Call me back" is checked.
    @TextInput(label = "Best time to call", required = true, maxLength = 40, displayCondition = "callBack")
    private String callBackTime;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public boolean isCallBack() { return callBack; }
    public void setCallBack(boolean callBack) { this.callBack = callBack; }
    public String getCallBackTime() { return callBackTime; }
    public void setCallBackTime(String callBackTime) { this.callBackTime = callBackTime; }
}
