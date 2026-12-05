package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.format.IntColorFields;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.DustColorTransitionOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-16. dust_color_transition{from_color:...,to_color:...} also reads RGB integers. */
@Mixin(DustColorTransitionOptions.class)
public abstract class DustColorTransitionOptionsMixin {
    @Shadow
    @Final
    @Mutable
    public static MapCodec<DustColorTransitionOptions> CODEC;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void vbp$intColour(CallbackInfo ci) {
        CODEC = IntColorFields.wrap(CODEC, "from_color", "to_color");
    }
}
