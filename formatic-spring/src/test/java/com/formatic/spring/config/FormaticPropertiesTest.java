package com.formatic.spring.config;

import com.formatic.core.access.FieldValueAccessors;
import com.formatic.core.access.FormaticMode;
import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.TextInput;
import com.formatic.core.annotation.handler.TextInputHandler;
import com.formatic.core.builder.BytecodeFormFieldMetadataBuilder;
import com.formatic.core.builder.CompileTimeFormFieldMetadataBuilder;
import com.formatic.core.builder.FormFieldMetadataBuilder;
import com.formatic.core.builder.ReflectionFormFieldMetadataBuilder;
import com.formatic.core.form.FieldIdStyle;
import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.service.OptionsProviderService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class FormaticPropertiesTest {
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void defaultsToDottedIdsAndRejectsInvalidConfiguration() {
        runner.run(context -> assertThat(context.getBean(FormaticProperties.class).getNested().getIdStyle())
                .isEqualTo(FieldIdStyle.DOT));
        runner.withPropertyValues("formatic.nested.id-style=INVALID")
                .run(context -> assertThat(context).hasFailed());
    }

    @AfterEach
    void restoreTheDefaultMode() {
        FieldValueAccessors.mode(FormaticMode.BYTECODE);
    }

    @ParameterizedTest
    @EnumSource(FormaticMode.class)
    void theModeSelectsTheInjectedBuilderAndTheValueAccessors(FormaticMode mode) {
        runner.withPropertyValues("formatic.mode=" + mode).run(context -> {
            FormaticProperties properties = context.getBean(FormaticProperties.class);
            var configuration = new FormaticSpringAutoConfiguration(properties);
            assertThat(FieldValueAccessors.mode()).isEqualTo(mode);

            var reflection = configuration.formFieldMetadataBuilder(List.of(new TextInputHandler()), properties);
            var bytecode = configuration.bytecodeFormFieldMetadataBuilder(List.of(new TextInputHandler()), properties);
            var compiled = configuration.compileTimeFormFieldMetadataBuilder(
                    mock(OptionsProviderService.class), reflection, properties);
            var beans = new DefaultListableBeanFactory();
            beans.registerSingleton("reflection", reflection);
            beans.registerSingleton("bytecode", bytecode);
            beans.registerSingleton("compiled", compiled);
            FormFieldMetadataBuilder selected = configuration.formaticMetadataBuilder(properties,
                    beans.getBeanProvider(ReflectionFormFieldMetadataBuilder.class),
                    beans.getBeanProvider(BytecodeFormFieldMetadataBuilder.class),
                    beans.getBeanProvider(CompileTimeFormFieldMetadataBuilder.class));
            assertThat(selected).isSameAs(switch (mode) {
                case REFLECTION -> reflection;
                case BYTECODE -> bytecode;
                case COMPILED -> compiled;
            });
        });
    }

    private final ApplicationContextRunner autoConfigured = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(FormaticSpringAutoConfiguration.class));

    @Test
    void theBuilderOfTheModeIsInjectedByDefault() {
        autoConfigured.withPropertyValues("formatic.mode=REFLECTION").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(FormFieldMetadataBuilder.class))
                    .isSameAs(context.getBean(ReflectionFormFieldMetadataBuilder.class));
        });
    }

    @Test
    void anApplicationBuilderMarkedPrimaryReplacesTheFormaticOne() {
        autoConfigured.withUserConfiguration(PrimaryBuilderConfiguration.class).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean("formaticMetadataBuilder");
            assertThat(context.getBean(FormFieldMetadataBuilder.class))
                    .isSameAs(context.getBean("applicationBuilder"));
            assertThat(context).hasSingleBean(BytecodeFormFieldMetadataBuilder.class);
        });
    }

    @Test
    void aBeanNamedFormaticMetadataBuilderReplacesTheFormaticOne() {
        autoConfigured.withBean("formaticMetadataBuilder", FormFieldMetadataBuilder.class,
                () -> type -> List.of()).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean("formaticMetadataBuilder", FormFieldMetadataBuilder.class)
                    .buildMetadata(Customer.class)).isEmpty();
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class PrimaryBuilderConfiguration {
        @Bean
        @Primary
        FormFieldMetadataBuilder applicationBuilder() {
            return type -> List.of();
        }
    }

    @Test
    void theModeDefaultsToBytecode() {
        runner.run(context -> assertThat(context.getBean(FormaticProperties.class).getMode())
                .isEqualTo(FormaticMode.BYTECODE));
    }

    @ParameterizedTest
    @EnumSource(FieldIdStyle.class)
    void allAutoConfiguredBuilderFactoriesUseTheConfiguredStyle(FieldIdStyle style) {
        runner.withPropertyValues("formatic.nested.id-style=" + style).run(context -> {
            FormaticProperties properties = context.getBean(FormaticProperties.class);
            FormaticSpringAutoConfiguration configuration = new FormaticSpringAutoConfiguration(properties);
            var reflection = configuration.formFieldMetadataBuilder(List.of(new TextInputHandler()), properties);
            var bytecode = configuration.bytecodeFormFieldMetadataBuilder(List.of(new TextInputHandler()), properties);
            var generated = configuration.compileTimeFormFieldMetadataBuilder(
                    mock(OptionsProviderService.class), reflection, properties);
            for (var builder : List.of(reflection, bytecode, generated)) {
                assertThat(builder.buildMetadata(Customer.class)).extracting(FormFieldMetadata::getName)
                        .containsExactly("address.street");
                assertThat(builder.buildMetadata(Customer.class)).extracting(FormFieldMetadata::getId)
                        .containsExactly(style.format("address.street"));
            }
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(FormaticProperties.class)
    static class PropertiesConfiguration {}

    public static class Customer {
        @NestedForm private Address address;
    }

    public static class Address {
        @TextInput private String street;
    }
}
