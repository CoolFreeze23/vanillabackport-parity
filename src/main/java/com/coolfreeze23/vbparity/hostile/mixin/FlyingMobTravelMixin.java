package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-C11: the current game's ghast and phantom use {@code LivingEntity.travelFlying}, which always decays by 0.91,
 * not by block friction while on the ground. Their input vector is zero, so the friction term is all that differs.
 * Only the two vanilla FlyingMobs are changed; other mods' FlyingMob subclasses keep 1.21.1 movement.
 */
@Mixin(FlyingMob.class)
public abstract class FlyingMobTravelMixin {
    @WrapOperation(method = "travel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float vbp$noGroundFriction(BlockState state, LevelReader level, BlockPos pos, Entity entity, Operation<Float> original) {
        Object self = this;
        if ((self instanceof Ghast || self instanceof Phantom) && ParityConfig.NATIVE_FLYING_TRAVEL.get()) {
            return 1.0F;
        }
        return original.call(state, level, pos, entity);
    }
}
