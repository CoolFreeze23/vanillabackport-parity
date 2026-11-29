package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.animals.water.BucketRelease;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-GW-15: no ambient sound at create time while a bucket releases its mob (native plays it after the data loads). */
@Mixin(EntityType.class)
public abstract class EntityTypeCreateSoundMixin {
    @WrapWithCondition(
        method = "create(Lnet/minecraft/server/level/ServerLevel;Ljava/util/function/Consumer;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/MobSpawnType;ZZ)Lnet/minecraft/world/entity/Entity;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;playAmbientSound()V"))
    private boolean vbp$noEarlyBucketSound(Mob mob) {
        return !BucketRelease.RELEASING.get();
    }
}
