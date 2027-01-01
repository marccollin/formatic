package com.formatic.core.builder;

import com.formatic.core.access.FieldValueAccessor;
import com.formatic.core.access.FieldValueAccessors;
import com.formatic.core.access.FormaticMode;
import com.formatic.core.annotation.NestedForm;
import com.formatic.core.annotation.handler.FormFieldAnnotationHandler;
import com.formatic.core.form.BytecodeAccessor;
import com.formatic.core.form.CachedFormMetadata;
import com.formatic.core.form.FormFieldMetadata;
import com.formatic.core.form.FieldIdStyle;
import com.formatic.core.form.FormGroups;
import com.formatic.core.form.FormMetadataNaming;
import com.formatic.core.form.ReflectionFallback;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class BytecodeFormFieldMetadataBuilder implements FormFieldMetadataBuilder {

    private static final System.Logger LOG = System.getLogger(BytecodeFormFieldMetadataBuilder.class.getName());

    private final List<FormFieldAnnotationHandler<?>> handlers;
    private final FieldIdStyle idStyle;
    private final Map<Class<?>, CachedFormMetadata> cache = new ConcurrentHashMap<>();

    public BytecodeFormFieldMetadataBuilder(List<FormFieldAnnotationHandler<?>> handlers) {
        this(handlers, FieldIdStyle.DOT);
    }

    public BytecodeFormFieldMetadataBuilder(List<FormFieldAnnotationHandler<?>> handlers, FieldIdStyle idStyle) {
        this.handlers = handlers;
        this.idStyle = Objects.requireNonNull(idStyle, "idStyle");
        LOG.log(System.Logger.Level.INFO, "BytecodeFormFieldMetadataBuilder initialized with {0} handlers", handlers.size());
    }

    /**
     *
     * Main entry point - identical to the reflection version
     */
    public List<FormFieldMetadata> buildMetadata(Class<?> clazz) {
        CachedFormMetadata cached = cache.computeIfAbsent(clazz, this::generateBytecodeAccessor);
        return cached.getMetadata();
    }

    /**
     * Reads the metadata by reflection, then generates with Byte Buddy the accessor class of
     * each form field, nested ones included. {@code @FormaticValidated} and
     * {@code FormaticHiddenValues} read and write the form's values through these accessors.
     */
    private CachedFormMetadata generateBytecodeAccessor(Class<?> clazz) {
        long startTime = System.nanoTime();

        List<FormFieldMetadata> metadata = analyzeWithReflection(clazz);
        try {
            List<FieldValueAccessor> accessors = new ArrayList<>();
            collectAccessors(clazz, accessors);
            long generated = accessors.stream().filter(FieldValueAccessor::generated).count();

            long duration = System.nanoTime() - startTime;
            LOG.log(System.Logger.Level.INFO, "Generated {0} of {1} field accessors for {2} in {3} ms - {4} fields",
                    generated, accessors.size(), clazz.getSimpleName(),
                    String.format(Locale.ROOT, "%.2f", duration / 1_000_000.0), metadata.size());

            return new BytecodeAccessor(metadata, accessors);

        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, () -> "Failed to generate the field accessors for "
                    + clazz.getSimpleName() + ", using reflection", e);
            return new ReflectionFallback(metadata);
        }
    }

    private void collectAccessors(Class<?> type, List<FieldValueAccessor> accessors) {
        for (Field field : type.getDeclaredFields()) {
            boolean nested = field.isAnnotationPresent(NestedForm.class);
            if (Modifier.isStatic(field.getModifiers())
                    || (!nested && handlers.stream().noneMatch(handler -> handler.supports(field)))) {
                continue;
            }
            accessors.add(FieldValueAccessors.of(field, FormaticMode.BYTECODE));
            if (nested) {
                collectAccessors(field.getType(), accessors);
            }
        }
    }

    /**
     * Analyze class with reflection
     */
    private List<FormFieldMetadata> analyzeWithReflection(Class<?> clazz) {
        return FormGroups.apply(clazz,
                FormMetadataNaming.apply(ReflectionMetadataScanner.scan(clazz, handlers), idStyle, clazz.getName()));
    }

}
