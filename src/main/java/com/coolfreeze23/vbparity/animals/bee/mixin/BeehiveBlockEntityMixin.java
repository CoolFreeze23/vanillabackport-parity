package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** PAS-FA-07: bees stay in under any rain. PAS-FA-17: a leashed bee entering its hive drops the lead. */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveBlockEntityMixin {
    @WrapOperation(method = "releaseOccupant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isRaining()Z"))
    private static boolean vbp$anyRain(Level level, Operation<Boolean> original,
                                       @com.llamalad7.mixinextras.sugar.Local(argsOnly = true, ordinal = 0) net.minecraft.core.BlockPos pos) {
        com.coolfreeze23.vbparity.sweep.env.EnvSystem env = BeeForaging.on() ? com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(level) : null;
        if (env != null) {
            // Native BeehiveBlockEntity.releaseOccupant: gameplay/bees_stay_in_hive at the hive.
            return env.getValue(com.coolfreeze23.vbparity.sweep.env.EnvAttributes.BEES_STAY_IN_HIVE, pos);
        }
        return BeeForaging.on() ? BeeForaging.rainKeepsBeesIn(level) : original.call(level);
    }

    @Inject(method = "addOccupant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;ejectPassengers()V", shift = At.Shift.AFTER))
    private void vbp$dropLeash(Entity occupant, CallbackInfo ci) {
        if (BeeForaging.on() && occupant instanceof Leashable leashable && leashable.isLeashed()) {
            leashable.dropLeash(true, true);
        }
    }
}
