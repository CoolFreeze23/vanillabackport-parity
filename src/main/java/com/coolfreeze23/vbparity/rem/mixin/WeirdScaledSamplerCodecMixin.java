package com.coolfreeze23.vbparity.rem.mixin;

import com.coolfreeze23.vbparity.rem.worldgen.PackDensityFunctions;
import com.mojang.serialization.MapCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** FIN-WORLDGEN-03: weird_scaled_sampler fails to load from a datapack file (native no longer has the type). */
@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$WeirdScaledSampler")
public abstract class WeirdScaledSamplerCodecMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/DensityFunctions;makeCodec(Lcom/mojang/serialization/MapCodec;)Lnet/minecraft/util/KeyDispatchDataCodec;"))
    private static MapCodec<?> vbp$rejectInDatapacks(MapCodec<?> codec) {
        return PackDensityFunctions.rejectingInDatapacks(codec);
    }
}
