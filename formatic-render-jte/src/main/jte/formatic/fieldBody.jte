@import com.formatic.core.form.FormFieldType
@import com.formatic.render.internal.FieldView
@import com.formatic.render.internal.FormStyle
@param FieldView view
@param FormStyle style
@param boolean group
@param boolean singleCheckbox
!{
    var field = view.metadata();
    var type = view.type();
    String selectWrapper = style.selectWrapper(field.isMultiple(), view.invalid());
}
        @if(view.needsMarker())
            <input type="hidden" name="${"_" + field.getName()}" value="on">
        @endif
        @if(group)
                @for(var option : view.options())
                    !{String id = field.getId() + "_" + option.getValue();}
                    <div class="${style.checkWrapper()}">
                        <input type="${type == FormFieldType.RADIO ? "radio" : "checkbox"}"
                               class="${view.controlClass(style)}" id="${id}" name="${field.getName()}"
                               value="${option.getValue()}" checked="${view.selected(option)}"
                               disabled="${field.isDisabled() || option.isDisabled()}"
                               required="${type == FormFieldType.RADIO && field.isRequired()}"
                               aria-invalid="${view.invalid() ? "true" : null}" aria-describedby="${view.describedBy()}">
                        <label class="${style.checkLabel(type == FormFieldType.RADIO)}" for="${id}">${option.getLabel()}</label>
                    </div>
                @endfor
        @elseif(singleCheckbox)
            <div class="${style.checkWrapper()}">
                <input type="checkbox" class="${view.controlClass(style)}" id="${field.getId()}"
                       name="${field.getName()}" value="true" checked="${view.checked()}"
                       required="${field.isRequired()}" disabled="${field.isDisabled()}"
                       aria-invalid="${view.invalid() ? "true" : null}" aria-describedby="${view.describedBy()}">
                <label class="${style.checkLabel(false)}" for="${field.getId()}">${field.getLabel()}</label>
            </div>
        @else
            @if(type == FormFieldType.SELECT)
                @template.formatic.wrap(css = selectWrapper, content = @`
                <select class="${view.controlClass(style)}" id="${field.getId()}" name="${field.getName()}"
                        data-formatic-depends-on="${view.dependsOn()}"
                        multiple="${field.isMultiple()}" required="${field.isRequired()}" disabled="${field.isDisabled()}"
                        aria-invalid="${view.invalid() ? "true" : null}" aria-describedby="${view.describedBy()}">
                    @if(view.emptyOption())
                        <option value="">${view.texts().emptyOption()}</option>
                    @endif
                    @for(var option : view.options())
                        <option value="${option.getValue()}" data-formatic-parent="${view.optionParent(option)}" selected="${view.selected(option)}"
                                disabled="${option.isDisabled()}">${option.getLabel()}</option>
                    @endfor
                </select>
                `)
            @elseif(type == FormFieldType.TEXTAREA)
                <textarea class="${view.controlClass(style)}" id="${field.getId()}" name="${field.getName()}"
                          required="${field.isRequired()}" disabled="${field.isDisabled()}" readonly="${field.isReadonly()}"
                          rows="${field.getRows() > 0 ? Integer.toString(field.getRows()) : null}"
                          cols="${field.getCols() > 0 ? Integer.toString(field.getCols()) : null}"
                          minlength="${field.getMinLength() > 0 ? Integer.toString(field.getMinLength()) : null}"
                          maxlength="${field.getMaxLength() >= 0 ? Integer.toString(field.getMaxLength()) : null}"
                          wrap="${FieldView.nonEmpty(field.getWrap())}" placeholder="${FieldView.nonEmpty(field.getPlaceholder())}"
                          aria-invalid="${view.invalid() ? "true" : null}" aria-describedby="${view.describedBy()}">${view.value()}</textarea>
            @else
                <input type="${view.inputType()}" id="${field.getId()}" name="${field.getName()}" value="${view.value()}"
                       class="${view.controlClass(style)}"
                       required="${field.isRequired()}" disabled="${field.isDisabled()}" readonly="${field.isReadonly()}"
                       minlength="${view.supportsLength() && field.getMinLength() > 0 ? Integer.toString(field.getMinLength()) : null}"
                       maxlength="${view.supportsLength() && field.getMaxLength() >= 0 ? Integer.toString(field.getMaxLength()) : null}"
                       min="${view.min()}" max="${view.max()}" step="${view.step()}"
                       alpha="${type == FormFieldType.COLOR && field.isAlpha() ? "alpha" : null}"
                       accept="${type == FormFieldType.FILE ? FieldView.nonEmpty(field.getAccept()) : null}"
                       multiple="${(type == FormFieldType.FILE || type == FormFieldType.EMAIL) && field.isMultiple()}"
                       pattern="${FieldView.nonEmpty(field.getPattern())}" title="${FieldView.nonEmpty(field.getTitle())}"
                       placeholder="${FieldView.nonEmpty(field.getPlaceholder())}"
                       aria-invalid="${view.invalid() ? "true" : null}" aria-describedby="${view.describedBy()}">
            @endif
        @endif
        @if(view.hasHelp())
            <small class="${style.helpClass()}" id="${field.getId() + "-help"}">${field.getHelpText()}</small>
        @endif
        @if(view.invalid())
            <div class="${style.errorClass()}" id="${field.getId() + "-errors"}" role="alert">
                @for(var error : view.field().errors())
                    <div>${error}</div>
                @endfor
            </div>
        @endif
