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

/**
 * Native ServerLevel.getCurrentDifficultyAt: the moon factor of local difficulty is {@code visual/moon_phase} at the
 * position (moon timeline, overworld only; elsewhere the default full moon), where 1.21.1 counts moon phases from the
 * day time in every dimension (so the Nether's and the End's local difficulty changed with the moon).
 */
@Mixin(Level.class)
public abstract class LocalDifficultyMoonEnvMixin {
    @WrapOperation(method = "getCurrentDifficultyAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getMoonBrightness()F"))
    private float vbparity$moonAtPos(Level level, Operation<Float> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = level.isClientSide() ? null : EnvRuntime.system(level);
        return system == null ? original.call(level) : DimensionType.MOON_BRIGHTNESS_PER_PHASE[system.getValue(EnvAttributes.MOON_PHASE, pos).index()];
    }
}
