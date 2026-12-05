package com.coolfreeze23.vbparity.rem.mixin.client;

import com.coolfreeze23.vbparity.rem.client.ClientDragonBreath;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.AreaEffectCloud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-16: on the client, a cloud's dragon breath carries the power the server sent. */
@Mixin(AreaEffectCloud.class)
public abstract class AreaEffectCloudClientPowerMixin {
    @ModifyReturnValue(method = "getParticle", at = @At("RETURN"))
    private ParticleOptions vbp$clientPower(ParticleOptions particle) {
        return ClientDragonBreath.cloudParticle((AreaEffectCloud) (Object) this, particle);
    }
}
