package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvSources;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps a biome file's native {@code attributes} field (see EnvSources). Only the data-pack codec, not the network one. */
@Mixin(Biome.class)
public abstract class BiomeCodecEnvMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
    private static Codec<Biome> vbparity$nativeFields(Codec<Biome> codec) {
        return EnvSources.wrapBiome(codec);
    }
}
