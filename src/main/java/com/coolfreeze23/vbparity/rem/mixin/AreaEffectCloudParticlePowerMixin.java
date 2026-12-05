package com.coolfreeze23.vbparity.rem.mixin;

import com.coolfreeze23.vbparity.rem.particle.DragonBreathPowers;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.AreaEffectCloud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-SERVER-16: clients with this add-on learn a cloud's dragon breath power when its particle is set. */
@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudParticlePowerMixin {
    @Inject(method = "setParticle", at = @At("HEAD"))
    private void vbp$sendPower(ParticleOptions particle, CallbackInfo ci) {
        AreaEffectCloud self = (AreaEffectCloud) (Object) this;
        DragonBreathPowers.cloudParticleSet(self, self.getParticle(), particle);
    }
}
