package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeParticleGroups;
import com.coolfreeze23.vbparity.frender.particle.NativeParticleCap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.ParticleGroup;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-01: pending particles join their group through the current game's cap (NativeParticleCap). A refused
 * particle gives its particle-limit slot back, as native ParticleEngine.tick does. Groups never pass 16384, so 1.21.1's
 * EvictingQueue never drops an old particle.
 */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineCapMixin {
    @Shadow
    @Final
    private Map<ParticleRenderType, Queue<Particle>> particles;

    @Shadow
    @Final
    private RandomSource random;

    @Shadow
    private void updateCount(ParticleGroup group, int count) {
        throw new AssertionError();
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Ljava/util/Queue;add(Ljava/lang/Object;)Z"))
    private boolean vbp$nativeCap(Queue<Particle> queue, Object element, Operation<Boolean> original) {
        if (FRender.particleCap() && element instanceof Particle particle) {
            int size = NativeParticleGroups.groupSize(this.particles, particle.getRenderType(), queue);
            if (!NativeParticleCap.accept(size, this.random)) {
                Optional<ParticleGroup> group = particle.getParticleGroup();
                if (group.isPresent()) {
                    this.updateCount(group.get(), -1);
                }
                return false;
            }
        }
        return original.call(queue, element);
    }
}
