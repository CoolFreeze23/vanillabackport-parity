package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.DragonFightDimensions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** HOS-B13: {@code DimensionType.DIRECT_CODEC} also reads and writes the current game's {@code has_ender_dragon_fight}. */
@Mixin(DimensionType.class)
public abstract class DimensionTypeCodecMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/ExtraCodecs;catchDecoderException(Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;"))
    private static Codec<DimensionType> vbp$dragonFightField(Codec<DimensionType> codec) {
        return DragonFightDimensions.wrap(codec);
    }
}
