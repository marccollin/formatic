@import com.formatic.render.FormRenderModel
@import com.formatic.render.internal.FormView
@import com.formatic.render.internal.FormStyle
@param FormRenderModel form
@param FormStyle style
<form class="${style.formClass()}" method="post" action="${form.action()}"
      enctype="${FormView.multipart(form) ? "multipart/form-data" : null}">
    @if(form.title() != null)
        <h2 class="${style.titleClass()}">${form.title()}</h2>
    @endif
    @if(form.successMessage() != null)
        <div class="${style.successClass()}" role="status">${form.successMessage()}</div>
    @endif
    @if(!form.globalErrors().isEmpty())
        <ul class="${style.globalErrorClass()}" role="alert">
            @for(var error : form.globalErrors())
                <li>${error}</li>
            @endfor
        </ul>
    @endif
    @for(var hidden : form.hiddenFields().entrySet())
        <input type="hidden" name="${hidden.getKey()}" value="${hidden.getValue()}">
    @endfor
    @template.formatic.wrap(css = style.fieldsGrid(), content = @`
        @for(var section : FormView.viewSections(form))
            @if(section.grouped())
                <fieldset class="${style.groupClass()}" data-formatic-group="${section.group()}">
                    @if(section.legend() != null)
                        <legend class="${style.groupLegendClass()}">${section.legend()}</legend>
                    @endif
                    @template.formatic.wrap(css = style.groupGrid(), content = @`
                        @for(var view : section.fields())
                            @template.formatic.field(view, style)
                        @endfor
                    `)
                </fieldset>
            @else
                @for(var view : section.fields())
                    @template.formatic.field(view, style)
                @endfor
            @endif
        @endfor
        <div class="${style.submitWrapper()}"><button class="${style.submitClass()}" type="submit">${form.texts().submit()}</button></div>
    `)
    @if(FormView.dependentSelectScript(form) != null)
        <script>$unsafe{FormView.dependentSelectScript(form)}</script>
    @endif
    @if(FormView.displayConditionScript(form) != null)
        <script>$unsafe{FormView.displayConditionScript(form)}</script>
    @endif
</form>
