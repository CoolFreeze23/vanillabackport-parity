package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvSources;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps a dimension type file's native {@code attributes}, {@code timelines} and {@code default_clock} fields (see EnvSources). */
@Mixin(DimensionType.class)
public abstract class DimensionTypeCodecEnvMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/ExtraCodecs;catchDecoderException(Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;"))
    private static Codec<DimensionType> vbparity$nativeFields(Codec<DimensionType> codec) {
        return EnvSources.wrapDimension(codec);
    }
}
