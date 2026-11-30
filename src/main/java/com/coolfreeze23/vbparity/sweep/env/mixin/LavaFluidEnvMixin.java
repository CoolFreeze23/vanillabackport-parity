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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.LavaFluid;

/** Native LavaFluid: slope distance, drop-off and tick delay follow {@code gameplay/fast_lava} (a dimension value). */
@Mixin(LavaFluid.class)
public abstract class LavaFluidEnvMixin {
    @WrapOperation(method = {"getSlopeFindDistance", "getDropOff", "getTickDelay"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ultraWarm()Z"))
    private boolean vbparity$fastLava(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) LevelReader reader) {
        if (reader instanceof Level level) {
            EnvSystem system = EnvRuntime.system(level);
            if (system != null) {
                return system.getDimensionValue(EnvAttributes.FAST_LAVA);
            }
        }
        return original.call(type);
    }
}
