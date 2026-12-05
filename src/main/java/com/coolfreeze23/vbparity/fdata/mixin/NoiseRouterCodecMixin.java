package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.worldgen.PreliminarySurfaceLevel;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.NoiseRouter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-WORLDGEN-03. Noise routers also read the current game's preliminary_surface_level field. */
@Mixin(NoiseRouter.class)
public abstract class NoiseRouterCodecMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<NoiseRouter> CODEC;

    @Inject(method = "<clinit>", at = @At("RETURN"))
    private static void vbp$nativeRouter(CallbackInfo ci) {
        CODEC = PreliminarySurfaceLevel.routerCodec(CODEC);
    }
}
