package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;

/** Native BeehiveBlockEntity.releaseOccupant: night is part of {@code gameplay/bees_stay_in_hive} (read at the rain check). */
@Mixin(BeehiveBlockEntity.class)
public abstract class BeehiveNightEnvMixin {
    @WrapOperation(method = "releaseOccupant", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isNight()Z"))
    private static boolean vbparity$nightInAttribute(Level level, Operation<Boolean> original) {
        return (!com.coolfreeze23.vbparity.animals.bee.BeeForaging.on() || EnvRuntime.system(level) == null) && original.call(level);
    }
}
