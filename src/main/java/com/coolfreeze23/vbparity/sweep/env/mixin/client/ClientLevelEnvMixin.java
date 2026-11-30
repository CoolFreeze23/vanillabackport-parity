package com.coolfreeze23.vbparity.sweep.env.mixin.client;

import com.coolfreeze23.vbparity.sweep.env.AmbientParticle;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.coolfreeze23.vbparity.sweep.env.NArgb;
import com.coolfreeze23.vbparity.sweep.env.client.EnvClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Optional;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.AmbientParticleSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 client level values: the sky colour is the camera probe's {@code visual/sky_color} (biomes interpolated,
 * day timeline, weather and lightning layers), the cloud colour {@code visual/cloud_color}, and the biome ambient
 * particles come from {@code visual/ambient_particles} at the block (every listed particle rolls, in order). Client only,
 * not tested in a client.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelEnvMixin {
    @Shadow
    public abstract void addParticle(net.minecraft.core.particles.ParticleOptions options, double x, double y, double z, double xs, double ys, double zs);

    @Inject(method = "getSkyColor", at = @At("HEAD"), cancellable = true)
    private void vbparity$skyColor(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Integer color = EnvClient.probe((ClientLevel) (Object) this, EnvAttributes.SKY_COLOR, partialTick);
        if (color != null) {
            cir.setReturnValue(NArgb.vec(color));
        }
    }

    @Inject(method = "getCloudColor", at = @At("HEAD"), cancellable = true)
    private void vbparity$cloudColor(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Integer color = EnvClient.probe((ClientLevel) (Object) this, EnvAttributes.CLOUD_COLOR, partialTick);
        if (color != null) {
            cir.setReturnValue(NArgb.vec(color));
        }
    }

    @WrapOperation(method = "doAnimateTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Biome;getAmbientParticle()Ljava/util/Optional;"))
    private Optional<AmbientParticleSettings> vbparity$ambientParticles(Biome biome, Operation<Optional<AmbientParticleSettings>> original,
                                                                       @Local(argsOnly = true) BlockPos.MutableBlockPos blockPos) {
        ClientLevel self = (ClientLevel) (Object) this;
        RandomSource random = self.random;
        EnvSystem system = EnvClient.visual(self);
        if (system == null) {
            return original.call(biome);
        }
        for (AmbientParticle particle : system.getValue(EnvAttributes.AMBIENT_PARTICLES, blockPos)) {
            if (particle.canSpawn(random)) {
                this.addParticle(particle.particle(), blockPos.getX() + random.nextDouble(), blockPos.getY() + random.nextDouble(),
                        blockPos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
            }
        }
        return Optional.empty();
    }
}
