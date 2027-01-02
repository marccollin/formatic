package com.formatic.spring.config;

import com.formatic.core.access.FieldValueAccessors;
import com.formatic.core.annotation.handler.*;
import com.formatic.core.builder.BytecodeFormFieldMetadataBuilder;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import com.formatic.core.builder.CompileTimeFormFieldMetadataBuilder;
import com.formatic.core.builder.FormFieldMetadataBuilder;
import com.formatic.core.service.OptionsProviderRegistry;
import com.formatic.core.service.OptionsProviderService;
import com.formatic.spring.registry.SpringOptionsProviderRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.util.List;

/**
 * Spring auto-configuration for the Formatic library.
 * <p>
 * This class registers default beans (form field input handlers, services, and registries)
 * only if no other user-defined beans of the same type are found in the Spring context.
 * <p>
 * The configuration is conditionally activated only if the class
 * `com.formatic.core.builder.FormFieldMetadataBuilder` is present on the classpath.
 */
@AutoConfiguration
@EnableConfigurationProperties(FormaticProperties.class)
@ConditionalOnClass(name = "com.formatic.core.builder.ReflectionFormFieldMetadataBuilder")
public class FormaticSpringAutoConfiguration {

    private static final Logger logger = LoggerFactory.getLogger(FormaticSpringAutoConfiguration.class);

    public FormaticSpringAutoConfiguration(FormaticProperties properties) {
        logger.info("FormaticSpringAutoConfiguration is being loaded!");
        // Validation reads field values in the same mode as the injected builder.
        FieldValueAccessors.mode(properties.getMode());
        logger.info("Formatic mode: {}", properties.getMode());
    }

    @Bean
    @ConditionalOnMissingBean
    public TextInputHandler textInputHandler() {
        return new TextInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public TextareaInputHandler textareaInputHandler() {
        return new TextareaInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public DateInputHandler dateInputHandler() {
        return new DateInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public ColorInputHandler colorInputHandler() {
        return new ColorInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public DateTimeInputHandler dateTimeInputHandler() {
        return new DateTimeInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public TimeInputHandler timeInputHandler() {
        return new TimeInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public RangeInputHandler rangeInputHandler() {
        return new RangeInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public NumberInputHandler numberInputHandler() {
        return new NumberInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public UrlInputHandler urlInputHandler() {
        return new UrlInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public PhoneInputHandler phoneInputHandler() {
        return new PhoneInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public RadioInputHandler radioInputHandler(OptionsProviderService optionsProviderService) {
        return new RadioInputHandler(optionsProviderService);
    }

    @Bean
    @ConditionalOnMissingBean
    public SelectInputHandler selectInputHandler(OptionsProviderService optionsProviderService) {
        return new SelectInputHandler(optionsProviderService);
    }

    @Bean
    @ConditionalOnMissingBean
    public EmailInputHandler emailInputHandler() {
        return new EmailInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public FileInputHandler fileInputHandler() {
        return new FileInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public PasswordInputHandler passwordInputHandler() {
        return new PasswordInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public HiddenInputHandler hiddenInputHandler() {
        return new HiddenInputHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public OptionsProviderRegistry optionsProviderRegistry(ApplicationContext applicationContext) {
        //Spring will automatically inject the ApplicationContext
        return new SpringOptionsProviderRegistry(applicationContext);
    }

    @Bean
    @ConditionalOnMissingBean
    public OptionsProviderService optionsProviderService(OptionsProviderRegistry registry) {
        //Spring will inject the OptionsProviderRegistry bean we just defined (or another if present)
        return new OptionsProviderService(registry);
    }

    @Bean
    @ConditionalOnMissingBean
    public CheckBoxHandler checkBoxHandler(OptionsProviderService optionsProviderService) {
        return new CheckBoxHandler(optionsProviderService);
    }

    /**
     * The builder of the {@code formatic.mode} property, injected wherever a
     * {@code FormFieldMetadataBuilder} is asked for. Not created when the application declares
     * its own {@code FormFieldMetadataBuilder} of another class, or a bean of this name.
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(name = "formaticMetadataBuilder", value = FormFieldMetadataBuilder.class,
            ignored = {ReflectionFormFieldMetadataBuilder.class, BytecodeFormFieldMetadataBuilder.class,
                    CompileTimeFormFieldMetadataBuilder.class})
    public FormFieldMetadataBuilder formaticMetadataBuilder(FormaticProperties properties,
                                                            ObjectProvider<ReflectionFormFieldMetadataBuilder> reflection,
                                                            ObjectProvider<BytecodeFormFieldMetadataBuilder> bytecode,
                                                            ObjectProvider<CompileTimeFormFieldMetadataBuilder> compiled) {
        return switch (properties.getMode()) {
            case REFLECTION -> reflection.getObject();
            case BYTECODE -> bytecode.getObject();
            case COMPILED -> compiled.getObject();
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public ReflectionFormFieldMetadataBuilder formFieldMetadataBuilder(List<FormFieldAnnotationHandler<?>> handlers,
                                                                       FormaticProperties properties) {
        logger.info("Creating FormFieldMetadataBuilder with {} handlers", handlers.size());

        return new ReflectionFormFieldMetadataBuilder(handlers, properties.getNested().getIdStyle());
    }

    @Bean
    @ConditionalOnClass(name = "net.bytebuddy.ByteBuddy")
    public BytecodeFormFieldMetadataBuilder bytecodeFormFieldMetadataBuilder(List<FormFieldAnnotationHandler<?>> handlers,
                                                                            FormaticProperties properties) {
        logger.info("Creating BytecodeFormFieldMetadataBuilder with {} handlers", handlers.size());
        return new BytecodeFormFieldMetadataBuilder(handlers, properties.getNested().getIdStyle());
    }

    @Bean
    @ConditionalOnClass
    public CompileTimeFormFieldMetadataBuilder compileTimeFormFieldMetadataBuilder(
            OptionsProviderService optionsProviderService,
            ReflectionFormFieldMetadataBuilder reflectionFormFieldMetadataBuilder,
            FormaticProperties properties) {
        logger.info("Creating CompileTimeFormFieldMetadataBuilder");
        return new CompileTimeFormFieldMetadataBuilder(optionsProviderService, reflectionFormFieldMetadataBuilder,
                properties.getNested().getIdStyle());
    }

}
