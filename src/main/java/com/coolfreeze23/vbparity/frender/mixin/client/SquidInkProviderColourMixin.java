package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import net.minecraft.client.particle.SquidInkParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** FIN-RENDER-11: native ink colours, black squid ink (0xFF000000) and glow ink ARGB.colorFromFloat(1, 0.2, 0.8, 0.6). */
@Mixin({SquidInkParticle.Provider.class, SquidInkParticle.GlowInkProvider.class})
public abstract class SquidInkProviderColourMixin {
    @ModifyArg(
        method = "createParticle(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/particle/SquidInkParticle;<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDILnet/minecraft/client/particle/SpriteSet;)V"),
        index = 7
    )
    private int vbp$nativeInkColour(int color) {
        if (!FRender.particleColours()) {
            return color;
        }
        return (Object) this instanceof SquidInkParticle.GlowInkProvider ? 0xFF33CC99 : 0xFF000000;
    }
}
