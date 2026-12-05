package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.PlayerCloudParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-RENDER-11: the panda sneeze cloud uses native (0.22, 1.0, 0.53) instead of 1.21.1's (200, 50, 120) floats. */
@Mixin(PlayerCloudParticle.SneezeProvider.class)
public abstract class SneezeParticleColourMixin {
    @WrapOperation(
        method = "createParticle(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/Particle;setColor(FFF)V")
    )
    private void vbp$nativeSneezeColour(Particle particle, float r, float g, float b, Operation<Void> original) {
        if (FRender.particleColours()) {
            original.call(particle, 0.22F, 1.0F, 0.53F);
        } else {
            original.call(particle, r, g, b);
        }
    }
}
