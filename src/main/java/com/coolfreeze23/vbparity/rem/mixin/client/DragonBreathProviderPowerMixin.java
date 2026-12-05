package com.coolfreeze23.vbparity.rem.mixin.client;

import com.coolfreeze23.vbparity.rem.particle.DragonBreathPower;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DragonBreathParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-16: native DragonBreathParticle.Provider applies the option's power ({@code particle.setPower(power)}). */
@Mixin(DragonBreathParticle.Provider.class)
public abstract class DragonBreathProviderPowerMixin {
    @Inject(method = "createParticle(Lnet/minecraft/core/particles/SimpleParticleType;Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDD)Lnet/minecraft/client/particle/Particle;",
        at = @At("RETURN"))
    private void vbp$power(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
                           CallbackInfoReturnable<Particle> cir) {
        Particle particle = cir.getReturnValue();
        if (particle != null && type instanceof DragonBreathPower power && DragonBreathPower.on()) {
            particle.setPower(power.power());
        }
    }
}
