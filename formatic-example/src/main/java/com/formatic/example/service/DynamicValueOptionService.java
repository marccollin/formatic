package com.formatic.example.service;

import com.formatic.core.form.SelectRadioOption;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * Service providing dynamic option lists for select and radio inputs.
 * <p>
 * Currently supplies hardcoded lists of cities and provinces used in form fields.
 */
@Service
public class DynamicValueOptionService {

    public List<SelectRadioOption> getCities() {
        return Arrays.asList(
                new SelectRadioOption("LONG", "Longueuil"),
                new SelectRadioOption("LON", "Londres"),
                new SelectRadioOption("NYC", "New York")
        );
    }

    /**
     * Cities tagged with their province, for a select declared with
     * {@code dependsOn = "provinceState"}.
     */
    public List<SelectRadioOption> getCitiesByProvince() {
        return Arrays.asList(
                new SelectRadioOption("MTL", "Montréal", "QC"),
                new SelectRadioOption("QCC", "Québec", "QC"),
                new SelectRadioOption("LONG", "Longueuil", "QC"),
                new SelectRadioOption("TOR", "Toronto", "ON"),
                new SelectRadioOption("OTT", "Ottawa", "ON"),
                new SelectRadioOption("CAL", "Calgary", "AL"),
                new SelectRadioOption("EDM", "Edmonton", "AL")
        );
    }

    public List<SelectRadioOption> getProvinces() {
        return Arrays.asList(
                new SelectRadioOption("QC", "Quebec"),
                new SelectRadioOption("ON", "Ontario"),
                new SelectRadioOption("AL", "Alberta")
        );
    }

}
