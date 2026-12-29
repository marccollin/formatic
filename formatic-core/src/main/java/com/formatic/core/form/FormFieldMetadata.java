package com.formatic.core.form;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents metadata for a form field used to generate HTML inputs dynamically.
 * <p>
 * This class stores common HTML input attributes as well as additional properties
 * specific to different input types (e.g., text, select, date).
 */
public class FormFieldMetadata {

    private String name;
    private FieldIdStyle idStyle = FieldIdStyle.DOT;
    private FormFieldType type;
    private FormDataType dataType;
    private FormDataType itemDataType;
    private String label;
    private boolean readonly;
    private boolean required;
    private String placeholder;
    private List<SelectRadioOption> options;
    private String optionsProvider;
    private String dependsOn;
    private int order;
    private String cssClass;
    private String outerCssClass;
    private Map<String, String> htmlAttributes = new HashMap<>();
    private String group;
    private String groupLegend;
    private String displayCondition;
    private String pattern;
    private String errorMessage;
    /** Rule-specific server-side messages, keyed by {@link FormErrorMessages} kind. */
    private Map<String, String> ruleMessages = new TreeMap<>();
    private String defaultValue;
    private FormDataValue typedDefaultValue;

    private String title;

    private String accept;

    private String minDate;
    private String maxDate;
    private String dateStep;
    private String minDateTime;
    private String maxDateTime;
    private String dateTimeStep;
    private String minTime;
    private String maxTime;
    private String timeStep;

    private boolean disabled;
    private boolean alpha;

    private double min = Double.NaN;
    private double max = Double.NaN;
    private double step = Double.NaN;
    private int minLength = -1;
    private int maxLength = -1;
    private int rows;
    private int cols;
    private String wrap;
    private boolean multiple;
    private String helpText;

    Map<String, Object> extraProperties;

    private String htmlAttributesString;

    public FormFieldMetadata(String name, FormFieldType type, String label, int order) {
        this.name = name;
        this.type = type;
        this.label = label;
        this.order = order;
    }

    //Default constructor for deserialization.
    public FormFieldMetadata() {
    }

    public FormFieldMetadata(FormFieldMetadata source) {
        //Copy primitive values and immutable String references.
        this.name = source.name;
        this.idStyle = source.idStyle;
        this.type = source.type;
        this.dataType = source.dataType;
        this.itemDataType = source.itemDataType;
        this.label = source.label;
        this.readonly = source.readonly;
        this.required = source.required;
        this.placeholder = source.placeholder;
        this.optionsProvider = source.optionsProvider;
        this.dependsOn = source.dependsOn;
        this.order = source.order;
        this.cssClass = source.cssClass;
        this.outerCssClass = source.outerCssClass;
        this.group = source.group;
        this.groupLegend = source.groupLegend;
        this.displayCondition = source.displayCondition;
        this.pattern = source.pattern;
        this.errorMessage = source.errorMessage;
        this.ruleMessages = new TreeMap<>(source.ruleMessages);
        this.defaultValue = source.defaultValue;
        this.typedDefaultValue = source.typedDefaultValue;
        this.title = source.title;
        this.accept = source.accept;
        this.minDate = source.minDate;
        this.maxDate = source.maxDate;
        this.dateStep = source.dateStep;
        this.minDateTime = source.minDateTime;
        this.maxDateTime = source.maxDateTime;
        this.dateTimeStep = source.dateTimeStep;
        this.minTime = source.minTime;
        this.maxTime = source.maxTime;
        this.timeStep = source.timeStep;
        this.disabled = source.disabled;
        this.alpha = source.alpha;
        this.min = source.min;
        this.max = source.max;
        this.step = source.step;
        this.minLength = source.minLength;
        this.maxLength = source.maxLength;
        this.rows = source.rows;
        this.cols = source.cols;
        this.wrap = source.wrap;
        this.multiple = source.multiple;
        this.helpText = source.helpText;
        this.htmlAttributesString = source.htmlAttributesString;

        //Copy collection containers without copying their elements.

        //1. options (List<SelectRadioOption>)
        if (source.options != null) {
            //Create a new list containing the original elements.
            //Mutable SelectRadioOption elements would also need a deep copy.
            //This assumes that the elements are immutable or a shallow copy is sufficient.
            this.options = new ArrayList<>(source.options);
        } else {
            this.options = null;
        }

        //2. htmlAttributes (Map<String, String>)
        if (source.htmlAttributes != null) {
            //Create a new HashMap containing all original key-value pairs.
            this.htmlAttributes = new HashMap<>(source.htmlAttributes);
        } else {
            this.htmlAttributes = new HashMap<>(); //Ensure the map is never null.
        }

        //3. extraProperties (Map<String, Object>)
        if (source.extraProperties != null) {
            this.extraProperties = new HashMap<>(source.extraProperties);
        } else {
            this.extraProperties = null;
        }
    }


    public Map<String, Object> getExtraProperties() {

        if(extraProperties==null){
            extraProperties=new HashMap<>();
        }

        return extraProperties;
    }

    public String getId() {
        return idStyle.format(name);
    }

    public String getValuePath() {
        return name.replace(".", "?.");
    }

    public void setIdStyle(FieldIdStyle idStyle) {
        this.idStyle = Objects.requireNonNull(idStyle, "idStyle");
    }


    public String getExtraAttributesAsHtml() {
        if (extraProperties == null || extraProperties.isEmpty()) return "";
        return extraProperties.entrySet().stream()
                .map(e -> e.getKey() + "=\"" + e.getValue() + "\"")
                .collect(Collectors.joining(" "));
    }


    public void setExtraProperties(Map<String, Object> extraProperties) {

        if(extraProperties==null){
            extraProperties=new HashMap<>();
        }

        this.extraProperties = extraProperties;
    }

    public String getHtmlAttributesString() {
        return this.htmlAttributesString;
    }

    public void setHtmlAttributesString(String htmlAttributesString) {
        this.htmlAttributesString = htmlAttributesString;
    }

    public void setHtmlAttributesString(String[] htmlAttributes) {

        this.htmlAttributesString = (htmlAttributes == null || htmlAttributes.length == 0) ? null :
                Arrays.stream(htmlAttributes)
                        .map(attr -> attr.split(":", 2))
                        .filter(parts -> parts.length == 2)
                        .map(parts -> parts[0].trim() + "=\"" + parts[1].trim() + "\"")
                        .collect(Collectors.joining(" "));
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FormFieldType getType() {
        return type;
    }

    public void setType(FormFieldType type) {
        this.type = type;
    }

    /** Null means the data type is unknown or requires an explicit mapping. */
    public FormDataType getDataType() {
        return dataType;
    }

    public void setDataType(FormDataType dataType) {
        this.dataType = dataType;
    }

    /** Scalar item kind for arrays; null means unknown or not applicable. */
    public FormDataType getItemDataType() {
        return itemDataType;
    }

    public void setItemDataType(FormDataType itemDataType) {
        this.itemDataType = itemDataType;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public boolean isReadonly() {
        return readonly;
    }

    public void setReadonly(boolean readonly) {
        this.readonly = readonly;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    public void setPlaceholder(String placeholder) {
        this.placeholder = placeholder;
    }

    public List<SelectRadioOption> getOptions() {
        return options;
    }

    public void setOptions(List<SelectRadioOption> options) {
        this.options = options;
    }

    public String getOptionsProvider() {
        return optionsProvider;
    }

    public void setOptionsProvider(String optionsProvider) {
        this.optionsProvider = optionsProvider;
    }

    /**
     * Full name of the master select that filters this field's options, or {@code null}.
     * For nested DTOs the name includes the nested prefix (for example {@code address.province}).
     */
    public String getDependsOn() {
        return dependsOn;
    }

    public void setDependsOn(String dependsOn) {
        this.dependsOn = dependsOn == null || dependsOn.isEmpty() ? null : dependsOn;
    }

    public int getOrder() {
        return order;
    }

    public void setOrder(int order) {
        this.order = order;
    }

    public String getCssClass() {
        return cssClass;
    }

    public void setCssClass(String cssClass) {
        this.cssClass = cssClass;
    }

    public String getOuterCssClass() {
        return outerCssClass;
    }

    public void setOuterCssClass(String outerCssClass) {
        this.outerCssClass = outerCssClass;
    }

    public Map<String, String> getHtmlAttributes() {
        Map<String, String> attrs = new HashMap<>();
        if (htmlAttributesString != null) {
            Arrays.stream(htmlAttributesString.split(","))
                    .map(attr -> attr.split("=", 2))
                    .filter(parts -> parts.length == 2)
                    .forEach(parts ->
                            attrs.put(parts[0].trim(), parts[1].trim().replaceAll("['\"]", "")));
        }
        return attrs;
    }

    public String getHtmlAttributesAsString() {
        if (htmlAttributes == null || htmlAttributes.isEmpty()) {
            return "";
        }
        return htmlAttributes.entrySet().stream()
                .map(e -> "data-" + e.getKey() + "=\"" + e.getValue() + "\"")
                .collect(Collectors.joining(","));
    }

    public void setHtmlAttributes(Map<String, String> htmlAttributes) {
        this.htmlAttributes = htmlAttributes;
    }

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    /** The legend of the field's group, or {@code null} when the group has none. */
    public String getGroupLegend() {
        return groupLegend;
    }

    public void setGroupLegend(String groupLegend) {
        this.groupLegend = groupLegend;
    }

    public String getDisplayCondition() {
        return displayCondition;
    }

    public void setDisplayCondition(String displayCondition) {
        this.displayCondition = displayCondition;
    }

    public String getPattern() {
        return pattern;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * Rule-specific server-side messages, keyed by kind ({@code required}, {@code pattern},
     * {@code length}, {@code range}, {@code format}, {@code choice}). Unmodifiable view.
     */
    public Map<String, String> getRuleMessages() {
        return Collections.unmodifiableMap(ruleMessages);
    }

    public void setRuleMessages(Map<String, String> ruleMessages) {
        this.ruleMessages = ruleMessages == null ? new TreeMap<>() : new TreeMap<>(ruleMessages);
    }

    /** Sets the message of one rule kind; a null or empty message removes it. */
    public void setRuleMessage(String kind, String message) {
        if (message == null || message.isEmpty()) {
            ruleMessages.remove(kind);
        } else {
            ruleMessages.put(kind, message);
        }
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public void setDefaultValue(String defaultValue) {
        this.defaultValue = defaultValue;
    }

    /** Optional schema default, independent of the legacy HTML default string. */
    public FormDataValue getTypedDefaultValue() {
        return typedDefaultValue;
    }

    public void setTypedDefaultValue(FormDataValue typedDefaultValue) {
        this.typedDefaultValue = typedDefaultValue;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public double getMin() {
        return min;
    }

    public void setMin(double min) {
        this.min = min;
    }

    public double getMax() {
        return max;
    }

    public void setMax(double max) {
        this.max = max;
    }

    public double getStep() {
        return step;
    }

    public void setStep(double step) {
        this.step = step;
    }

    public int getMinLength() {
        return minLength;
    }

    public void setMinLength(int minLength) {
        this.minLength = minLength;
    }

    public int getMaxLength() {
        return maxLength;
    }

    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
    }

    public int getRows() {
        return rows;
    }

    public void setRows(int rows) {
        this.rows = rows;
    }

    public int getCols() {
        return cols;
    }

    public void setCols(int cols) {
        this.cols = cols;
    }

    public String getWrap() {
        return wrap;
    }

    public void setWrap(String wrap) {
        this.wrap = wrap;
    }

    public boolean isMultiple() {
        return multiple;
    }

    public void setMultiple(boolean multiple) {
        this.multiple = multiple;
    }

    public String getHelpText() {
        return helpText;
    }

    public void setHelpText(String helpText) {
        this.helpText = helpText;
    }

    public String getMinDate() {
        return minDate;
    }

    public void setMinDate(String minDate) {
        this.minDate = minDate;
    }

    public String getMaxDate() {
        return maxDate;
    }

    public void setMaxDate(String maxDate) {
        this.maxDate = maxDate;
    }

    public String getDateStep() {
        return dateStep;
    }

    public void setDateStep(String dateStep) {
        this.dateStep = dateStep;
    }

    public String getMinDateTime() {
        return minDateTime;
    }

    public void setMinDateTime(String minDateTime) {
        this.minDateTime = minDateTime;
    }

    public String getMaxDateTime() {
        return maxDateTime;
    }

    public void setMaxDateTime(String maxDateTime) {
        this.maxDateTime = maxDateTime;
    }

    public String getDateTimeStep() {
        return dateTimeStep;
    }

    public void setDateTimeStep(String dateTimeStep) {
        this.dateTimeStep = dateTimeStep;
    }

    public String getMinTime() {
        return minTime;
    }

    public void setMinTime(String minTime) {
        this.minTime = minTime;
    }

    public String getMaxTime() {
        return maxTime;
    }

    public void setMaxTime(String maxTime) {
        this.maxTime = maxTime;
    }

    public String getTimeStep() {
        return timeStep;
    }

    public void setTimeStep(String timeStep) {
        this.timeStep = timeStep;
    }

    public String getAccept() {
        return accept;
    }

    public void setAccept(String accept) {
        this.accept = accept;
    }

    public boolean isDisabled() {
        return disabled;
    }

    public void setDisabled(boolean disabled) {
        this.disabled = disabled;
    }

    public boolean isAlpha() {
        return alpha;
    }

    public void setAlpha(boolean alpha) {
        this.alpha = alpha;
    }
}
