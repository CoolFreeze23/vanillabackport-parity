package com.coolfreeze23.vbparity.systems.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Codecs of the current game that 1.21.1's {@code ExtraCodecs} lacks. */
public final class NativeCodecs {
    public static final Codec<Float> NON_NEGATIVE_FLOAT = Codec.FLOAT.validate(
        f -> f >= 0.0F ? DataResult.success(f) : DataResult.error(() -> "Value must be non-negative: " + f));

    private NativeCodecs() {
    }

    /** The registered sound event with this id, or a direct holder of a variable-range event with it. */
    public static Holder<SoundEvent> sound(String path) {
        ResourceLocation id = ResourceLocation.withDefaultNamespace(path);
        return BuiltInRegistries.SOUND_EVENT.getHolder(id)
            .<Holder<SoundEvent>>map(h -> h)
            .orElseGet(() -> Holder.direct(SoundEvent.createVariableRangeEvent(id)));
    }

    public static Holder<SoundEvent> holder(SoundEvent event) {
        return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(event);
    }
}
