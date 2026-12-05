package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.worldgen.StrictFlatLayer;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.flat.FlatLayerInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-WORLDGEN-03. A superflat layer needs an existing block (native holderByNameCodec, no air default). */
@Mixin(FlatLayerInfo.class)
public abstract class FlatLayerInfoCodecMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<FlatLayerInfo> CODEC;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void vbp$strictBlock(CallbackInfo ci) {
        CODEC = StrictFlatLayer.wrap(CODEC);
    }
}
