package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.SquidInkParticle;
import net.minecraft.util.FastColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-RENDER-11: native SquidInkParticle reads the packed colour as 0-1 floats (ARGB.redFloat), not as 0-255 values. */
@Mixin(SquidInkParticle.class)
public abstract class SquidInkParticleColourMixin {
    @Inject(method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDILnet/minecraft/client/particle/SpriteSet;)V", at = @At("TAIL"))
    private void vbp$floatColour(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, int packedColor,
                                 SpriteSet sprites, CallbackInfo ci) {
        if (FRender.particleColours()) {
            ((SquidInkParticle) (Object) this).setColor(FastColor.ARGB32.red(packedColor) / 255.0F, FastColor.ARGB32.green(packedColor) / 255.0F,
                FastColor.ARGB32.blue(packedColor) / 255.0F);
        }
    }
}
