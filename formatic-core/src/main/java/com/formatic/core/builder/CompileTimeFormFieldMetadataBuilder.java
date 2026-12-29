package com.formatic.core.builder;

import com.formatic.core.form.SelectRadioOption;
import com.formatic.core.form.FormConstraintValidator;
import com.formatic.core.form.ConstraintValidationException;
import com.formatic.core.form.FieldIdStyle;
import com.formatic.core.form.FormGroups;
import com.formatic.core.form.FormMetadataNaming;
import com.formatic.core.service.OptionsProviderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import com.formatic.core.form.FormFieldMetadata;

public class CompileTimeFormFieldMetadataBuilder implements FormFieldMetadataBuilder {

    private static final Logger log = LoggerFactory.getLogger(CompileTimeFormFieldMetadataBuilder.class);

    //Expected suffix of the generated class (e.g., UserFormFormMetadata)
    private static final String ACCESSOR_SUFFIX = "FormMetadata";

    //Cache to store the List<FormFieldMetadata> once loaded
    private final Map<Class<?>, List<FormFieldMetadata>> cache = new ConcurrentHashMap<>();

    private final OptionsProviderService optionsProviderService;
    private final ReflectionFormFieldMetadataBuilder reflectionFormFieldMetadataBuilder;
    private final FieldIdStyle idStyle;

    public CompileTimeFormFieldMetadataBuilder(OptionsProviderService optionsProviderService,
                                              ReflectionFormFieldMetadataBuilder reflectionFormFieldMetadataBuilder) {
        this(optionsProviderService, reflectionFormFieldMetadataBuilder, FieldIdStyle.DOT);
    }

    public CompileTimeFormFieldMetadataBuilder(OptionsProviderService optionsProviderService,
                                              ReflectionFormFieldMetadataBuilder reflectionFormFieldMetadataBuilder,
                                              FieldIdStyle idStyle) {
        this.optionsProviderService = optionsProviderService;
        this.reflectionFormFieldMetadataBuilder = reflectionFormFieldMetadataBuilder;
        this.idStyle = Objects.requireNonNull(idStyle, "idStyle");
    }

    @Override
    public List<FormFieldMetadata> buildMetadata(Class<?> clazz) {
        //Caching ensures that reflection is used only once per Class<?>
        return cache.computeIfAbsent(clazz, this::loadFromGeneratedClass);
    }

    @SuppressWarnings("unchecked")
    private List<FormFieldMetadata> loadFromGeneratedClass(Class<?> clazz) {
        //Constructs the expected class name: <Package>.<Class>FormMetadata
        String accessorClassName = clazz.getName() + ACCESSOR_SUFFIX;

        try {
            //Try to load class
            Class<?> accessorClass = Class.forName(accessorClassName, true, clazz.getClassLoader());

            //Get static method
            Method getMetadataMethod = accessorClass.getMethod("getMetadata");

            //Class static method to get metadata
            List<FormFieldMetadata> metadata = FormMetadataNaming.apply(
                    (List<FormFieldMetadata>) getMetadataMethod.invoke(null), idStyle, clazz.getName());

            for (FormFieldMetadata field : metadata) {
                FormConstraintValidator.validate(field, clazz.getName() + "." + field.getName());
            }

            //Resolve dynamically option value (radio button, select... before caching
            List<FormFieldMetadata> resolvedMetadata = resolveDynamicOptions(metadata);

            log.info("Loaded metadata for {}... Fields: {}", clazz.getSimpleName(), resolvedMetadata.size());

            //sort and put in a immuable list
            //Groups are checked on the final order
            return Collections.unmodifiableList(FormGroups.apply(clazz, resolvedMetadata.stream()
                    .sorted(Comparator.comparingInt(FormFieldMetadata::getOrder))
                    .toList()));


        } catch (ConstraintValidationException e) {
            throw e;
        } catch (ClassNotFoundException e) {
            log.warn("Generated metadata class {} not found for {}. Please ensure Annotation Processor is running.",
                    accessorClassName, clazz.getSimpleName());
            return Collections.emptyList();
        } catch (Exception e) {
            log.error("Failed to load or invoke getMetadata() on generated class {} for {}",
                    accessorClassName, clazz.getSimpleName(), e);
            return Collections.emptyList();
        }
    }

    private List<FormFieldMetadata> resolveDynamicOptions(List<FormFieldMetadata> metadata) {
        List<FormFieldMetadata> resolvedMetadata = new ArrayList<>(metadata.size());

        for (FormFieldMetadata fieldMeta : metadata) {
            String providerName = fieldMeta.getOptionsProvider();

            if (providerName != null && !providerName.isEmpty()) {

                try {
                    List<SelectRadioOption> dynamicOptions = optionsProviderService.loadOptions(providerName);

                    //update options
                    fieldMeta.setOptions(dynamicOptions);

                    resolvedMetadata.add(fieldMeta);

                } catch (Exception e) {
                    log.error("Failed to invoke provider method '{}' for field {}", providerName, fieldMeta.getName(), e);
                    resolvedMetadata.add(fieldMeta);
                }
            } else {
                resolvedMetadata.add(fieldMeta);
            }
        }
        return resolvedMetadata;
    }

}