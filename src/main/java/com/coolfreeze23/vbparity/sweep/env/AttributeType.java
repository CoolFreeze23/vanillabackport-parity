package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.sweep.env.modifier.AttributeModifier;
import com.google.common.collect.ImmutableBiMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** Native 26.2 {@code AttributeType}: value codec, allowed modifiers and the four lerp functions of one value type. */
public record AttributeType<Value>(
        String name,
        Codec<Value> valueCodec,
        Map<AttributeModifier.OperationId, AttributeModifier<Value, ?>> modifierLibrary,
        Codec<AttributeModifier<Value, ?>> modifierCodec,
        LerpFunction<Value> keyframeLerp,
        LerpFunction<Value> stateChangeLerp,
        LerpFunction<Value> spatialLerp,
        LerpFunction<Value> partialTickLerp,
        @Nullable ToFloat<Value> toFloat) {

    @FunctionalInterface
    public interface ToFloat<Value> {
        float applyAsFloat(Value value);
    }

    public static <Value> AttributeType<Value> ofInterpolated(String name, Codec<Value> valueCodec,
            Map<AttributeModifier.OperationId, AttributeModifier<Value, ?>> modifierLibrary, LerpFunction<Value> lerp) {
        return ofInterpolated(name, valueCodec, modifierLibrary, lerp, lerp, null);
    }

    public static <Value> AttributeType<Value> ofInterpolated(String name, Codec<Value> valueCodec,
            Map<AttributeModifier.OperationId, AttributeModifier<Value, ?>> modifierLibrary, LerpFunction<Value> lerp,
            LerpFunction<Value> partialTickLerp, @Nullable ToFloat<Value> toFloat) {
        return new AttributeType<>(name, valueCodec, modifierLibrary, createModifierCodec(modifierLibrary), lerp, lerp, lerp, partialTickLerp, toFloat);
    }

    public static <Value> AttributeType<Value> ofNotInterpolated(String name, Codec<Value> valueCodec,
            Map<AttributeModifier.OperationId, AttributeModifier<Value, ?>> modifierLibrary) {
        return new AttributeType<>(name, valueCodec, modifierLibrary, createModifierCodec(modifierLibrary),
                LerpFunction.ofStep(1.0F), LerpFunction.ofStep(0.0F), LerpFunction.ofStep(0.5F), LerpFunction.ofStep(0.0F), null);
    }

    public static <Value> AttributeType<Value> ofNotInterpolated(String name, Codec<Value> valueCodec) {
        return ofNotInterpolated(name, valueCodec, Map.of());
    }

    private static <Value> Codec<AttributeModifier<Value, ?>> createModifierCodec(Map<AttributeModifier.OperationId, AttributeModifier<Value, ?>> modifiers) {
        ImmutableBiMap<AttributeModifier.OperationId, AttributeModifier<Value, ?>> lookup =
                ImmutableBiMap.<AttributeModifier.OperationId, AttributeModifier<Value, ?>>builder()
                        .put(AttributeModifier.OperationId.OVERRIDE, AttributeModifier.override())
                        .putAll(modifiers)
                        .buildOrThrow();
        // Native ExtraCodecs.idResolverCodec(OperationId.CODEC, lookup::get, inverse::get).
        return AttributeModifier.OperationId.CODEC.flatXmap(
                id -> {
                    AttributeModifier<Value, ?> modifier = lookup.get(id);
                    return modifier != null ? DataResult.success(modifier) : DataResult.error(() -> "Unknown element id: " + id);
                },
                modifier -> {
                    AttributeModifier.OperationId id = lookup.inverse().get(modifier);
                    return id != null ? DataResult.success(id) : DataResult.error(() -> "Element with unknown id: " + modifier);
                });
    }

    public void checkAllowedModifier(AttributeModifier<Value, ?> modifier) {
        if (modifier != AttributeModifier.override() && !this.modifierLibrary.containsValue(modifier)) {
            throw new IllegalArgumentException("Modifier " + modifier + " is not valid for " + this);
        }
    }

    public float toFloat(Value value) {
        if (this.toFloat == null) {
            throw new IllegalStateException(value + " cannot be represented as a float");
        }
        return this.toFloat.applyAsFloat(value);
    }

    @Override
    public String toString() {
        return "minecraft:" + this.name;
    }
}
