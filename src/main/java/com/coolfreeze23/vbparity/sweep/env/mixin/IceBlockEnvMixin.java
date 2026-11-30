package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import net.minecraft.world.level.block.IceBlock;

/** Native IceBlock: {@code gameplay/water_evaporates} at the block replaces 1.21.1's ultrawarm check (breaking, melting). */
@Mixin(IceBlock.class)
public abstract class IceBlockEnvMixin {
    @WrapOperation(method = {"playerDestroy", "melt"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ultraWarm()Z"))
    private boolean vbparity$waterEvaporates(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(type) : system.getValue(EnvAttributes.WATER_EVAPORATES, pos);
    }
}
