package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.format.IntColorFields;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.DustParticleOptions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-16. dust{color:...} also reads an RGB integer. */
@Mixin(DustParticleOptions.class)
public abstract class DustParticleOptionsMixin {
    @Shadow
    @Final
    @Mutable
    public static MapCodec<DustParticleOptions> CODEC;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void vbp$intColour(CallbackInfo ci) {
        CODEC = IntColorFields.wrap(CODEC, "color");
    }
}
