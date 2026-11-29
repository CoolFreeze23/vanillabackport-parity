package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Small physics parts of the current game's LivingEntity.
 * <ul>
 *   <li>VP-MV09 (native_velocity_cutoff): a player's horizontal motion is zeroed only when its speed is under 0.003
 *   ({@code horizontalDistanceSqr < 9e-6}), not per axis; other entities keep the per-axis rule.</li>
 *   <li>VP-MV14 (native_powder_snow_climb): the leather-boots powder snow climb tests "was in powder snow last tick".</li>
 *   <li>VP-MV15 (native_player_fixes): a knockback with no direction draws its jitter from the entity's random.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPhysicsMixin extends Entity {
    protected LivingEntityPhysicsMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V", ordinal = 0))
    private void vbp$playerSpeedCutoff(LivingEntity self, double x, double y, double z, Operation<Void> original) {
        if (self instanceof Player && ParityConfig.NATIVE_VELOCITY_CUTOFF.get()) {
            Vec3 m = self.getDeltaMovement();
            boolean stop = m.horizontalDistanceSqr() < 9.0E-6;
            original.call(self, stop ? 0.0 : m.x, y, stop ? 0.0 : m.z);
            return;
        }
        original.call(self, x, y, z);
    }

    @WrapOperation(method = "handleRelativeFrictionAndCalculateMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean vbp$wasInPowderSnow(BlockState state, Block block, Operation<Boolean> original) {
        return ParityConfig.NATIVE_POWDER_SNOW_CLIMB.get() ? this.wasInPowderSnow : original.call(state, block);
    }

    @Redirect(method = "knockback", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D"))
    private double vbp$knockbackRandom() {
        return ParityConfig.NATIVE_PLAYER_FIXES.get() ? this.random.nextDouble() : Math.random();
    }
}
