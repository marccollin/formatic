package com.formatic.core.access;

import net.bytebuddy.ByteBuddy;
import net.bytebuddy.description.field.FieldDescription;
import net.bytebuddy.description.type.TypeDescription;
import net.bytebuddy.implementation.ExceptionMethod;
import net.bytebuddy.implementation.FixedValue;
import net.bytebuddy.implementation.Implementation;
import net.bytebuddy.implementation.bytecode.StackManipulation;
import net.bytebuddy.implementation.bytecode.assign.Assigner;
import net.bytebuddy.implementation.bytecode.assign.TypeCasting;
import net.bytebuddy.implementation.bytecode.member.FieldAccess;
import net.bytebuddy.implementation.bytecode.member.MethodReturn;
import net.bytebuddy.implementation.bytecode.member.MethodVariableAccess;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;

import static net.bytebuddy.matcher.ElementMatchers.named;

/**
 * Generates, for one field, a class that reads and writes it with plain field instructions.
 * The class is a hidden nestmate of the field's declaring class, which grants it access to
 * private fields.
 */
final class GeneratedFieldValueAccessors {
    private static final ByteBuddy BYTE_BUDDY = new ByteBuddy();

    private GeneratedFieldValueAccessors() {
    }

    static FieldValueAccessor generate(Field field) throws ReflectiveOperationException {
        Class<?> owner = field.getDeclaringClass();
        TypeDescription ownerType = TypeDescription.ForLoadedType.of(owner);
        FieldDescription.InDefinedShape description = new FieldDescription.ForLoadedField(field);
        boolean writable = FieldValueAccessors.writable(field);

        StackManipulation read = new StackManipulation.Compound(
                MethodVariableAccess.REFERENCE.loadFrom(1),
                TypeCasting.to(ownerType),
                FieldAccess.forField(description).read(),
                Assigner.DEFAULT.assign(description.getType(), TypeDescription.Generic.OBJECT,
                        Assigner.Typing.DYNAMIC),
                MethodReturn.REFERENCE);
        Implementation write = writable
                ? new Implementation.Simple(
                        MethodVariableAccess.REFERENCE.loadFrom(1),
                        TypeCasting.to(ownerType),
                        MethodVariableAccess.REFERENCE.loadFrom(2),
                        Assigner.DEFAULT.assign(TypeDescription.Generic.OBJECT, description.getType(),
                                Assigner.Typing.DYNAMIC),
                        FieldAccess.forField(description).write(),
                        MethodReturn.VOID)
                : ExceptionMethod.throwing(IllegalStateException.class, FieldValueAccessors.notWritable(field));

        byte[] bytes = BYTE_BUDDY.subclass(Object.class)
                .name(owner.getName() + "$FormaticAccessor$" + field.getName())
                .implement(FieldValueAccessor.class)
                .method(named("get")).intercept(new Implementation.Simple(read))
                .method(named("set")).intercept(write)
                .method(named("writable")).intercept(FixedValue.value(writable))
                .method(named("generated")).intercept(FixedValue.value(true))
                .make()
                .getBytes();

        MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup())
                .defineHiddenClass(bytes, true, MethodHandles.Lookup.ClassOption.NESTMATE);
        try {
            return (FieldValueAccessor) lookup.findConstructor(lookup.lookupClass(), MethodType.methodType(void.class))
                    .invoke();
        } catch (ReflectiveOperationException | RuntimeException | Error exception) {
            throw exception;
        } catch (Throwable throwable) {
            throw new IllegalStateException(throwable);
        }
    }
}
