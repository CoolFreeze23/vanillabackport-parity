package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.sweep.mobs.ExplosionBlockParticles;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-EN10: native {@code ServerLevel.explode} sends the explosion's block particles and its block count (the calculated
 * positions, read before 1.21.1 clears them for explosions that keep their blocks) with the explode packet. Here they
 * follow it in the optional payload.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelExplosionParticlesMixin {
    @WrapOperation(method = "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/level/Explosion;",
        at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/level/ServerLevel;explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;ZLnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/level/Explosion;"))
    private Explosion vbp$countBlocks(ServerLevel level, Entity source, DamageSource damageSource, ExplosionDamageCalculator calculator,
                                      double x, double y, double z, float radius, boolean fire, Level.ExplosionInteraction interaction,
                                      boolean spawnParticles, ParticleOptions small, ParticleOptions large, Holder<SoundEvent> sound,
                                      Operation<Explosion> original) {
        Explosion explosion = original.call(level, source, damageSource, calculator, x, y, z, radius, fire, interaction, spawnParticles, small, large, sound);
        ExplosionBlockParticles.record(new Vec3(x, y, z), radius, explosion.getToBlow().size());
        return explosion;
    }

    @WrapOperation(method = "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/level/Explosion;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void vbp$sendBlockParticles(ServerGamePacketListenerImpl connection, Packet<?> packet, Operation<Void> original) {
        original.call(connection, packet);
        ExplosionBlockParticles.sendTo(connection.player);
    }
}
