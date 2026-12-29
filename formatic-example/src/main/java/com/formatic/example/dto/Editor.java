package com.formatic.example.dto;

import com.formatic.core.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;


@Form(title = "#{editor.title}", groups = {
        @FieldGroup(name = "address", legend = "#{editor.address}"),
        @FieldGroup(name = "card", legend = "#{editor.card}")
})
public class Editor {

    @HiddenInput
    private Long idEditeur;

    @TextInput(minLength = 2, maxLength = 20, label = "name")
    private String name;

    @TextInput(group = "address")
    private String address;

    @TextInput(group = "address")
    private String address2;

    @SelectInput(optionsProvider = "getProvinces", required = true, group = "address")
    private String provinceState;

    //Master-detail: only the cities of the selected province are shown.
    @SelectInput(optionsProvider = "getCitiesByProvince", dependsOn = "provinceState", required = true, group = "address")
    private String city;

    @TextInput(defaultValue = "Canada", disabled = true, group = "address")
    private String country;

    @TextInput(pattern = "[A-Za-z][0-9][A-Za-z] [0-9][A-Za-z][0-9]", maxLength = 7, placeholder = "A1A 1A1", title = "#{editor.postalCode.title}", group = "address",
            helpText = "#{editor.postalCode.help}")
    private String codePostal;

    @PhoneInput(pattern = "[0-9]{3}-[0-9]{3}-[0-9]{4}", placeholder = "514-272-2323")
    private String phone;

    @CheckboxInput
    private boolean confidential;

    @EmailInput
    private String email;

    @UrlInput
    private String webSite;

    @DateInput(label = "#{birthDate}")
    private LocalDate birthDate;

    @DateTimeInput(min = "2025-01-01T09:00", max = "2025-12-31T17:00", step = "60", defaultValue = "2025-03-08T10:30")
    private LocalDateTime appointment;

    @TimeInput(min = "09:00", max = "17:00", step = "300", defaultValue = "09:15")
    private LocalTime contactTime;

    @RangeInput(min = 0, max = 100, step = 5, defaultValue = "50")
    private double satisfaction;

    @ColorInput(defaultValue = "#336699")
    private String favoriteColor;

    @ColorInput(alpha = true)
    private String overlayColor;

    @TextareaInput(rows = 5, cols = 50, required = true, placeholder = "#{editor.comment.placeholder}",
            helpText = "#{editor.comment.help}")
    private String comment;

    @CheckboxInput(options = {"sportCheck:#{editor.interest.sport}", "musiqueCheck:#{editor.interest.music}",
            "lectureCheck:#{editor.interest.reading}"})
    private List<String> interest;

    @RadioInput(options = {"visa:Visa", "paypal:Paypal"})
    private String paymentMethod;

    //Shown only when the Visa payment method is selected. Every field of the "card" group is
    //conditional, so the whole group, legend included, is hidden for PayPal.
    @TextInput(label = "Card holder", displayCondition = "paymentMethod=visa", group = "card")
    private String cardHolder;

    @TextInput(label = "Card number", pattern = "[0-9 ]{12,23}", maxLength = 23, placeholder = "4111 1111 1111 1111",
            displayCondition = "paymentMethod=visa", group = "card")
    private String cardNumber;

    public Long getIdEditeur() {
        return idEditeur;
    }

    public void setIdEditeur(Long idEditeur) {
        this.idEditeur = idEditeur;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getAddress2() {
        return address2;
    }

    public void setAddress2(String address2) {
        this.address2 = address2;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getProvinceState() {
        return provinceState;
    }

    public void setProvinceState(String provinceState) {
        this.provinceState = provinceState;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCodePostal() {
        return codePostal;
    }

    public void setCodePostal(String codePostal) {
        this.codePostal = codePostal;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isConfidential() {
        return confidential;
    }

    public void setConfidential(boolean confidential) {
        this.confidential = confidential;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getWebSite() {
        return webSite;
    }

    public void setWebSite(String webSite) {
        this.webSite = webSite;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public LocalDateTime getAppointment() {
        return appointment;
    }

    public void setAppointment(LocalDateTime appointment) {
        this.appointment = appointment;
    }

    public LocalTime getContactTime() {
        return contactTime;
    }

    public void setContactTime(LocalTime contactTime) {
        this.contactTime = contactTime;
    }

    public double getSatisfaction() {
        return satisfaction;
    }

    public void setSatisfaction(double satisfaction) {
        this.satisfaction = satisfaction;
    }

    public String getFavoriteColor() {
        return favoriteColor;
    }

    public void setFavoriteColor(String favoriteColor) {
        this.favoriteColor = favoriteColor;
    }

    public String getOverlayColor() {
        return overlayColor;
    }

    public void setOverlayColor(String overlayColor) {
        this.overlayColor = overlayColor;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public List<String> getInterest() {
        return interest;
    }

    public void setInterest(List<String> interest) {
        this.interest = interest;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getCardHolder() {
        return cardHolder;
    }

    public void setCardHolder(String cardHolder) {
        this.cardHolder = cardHolder;
    }

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
    }
}
