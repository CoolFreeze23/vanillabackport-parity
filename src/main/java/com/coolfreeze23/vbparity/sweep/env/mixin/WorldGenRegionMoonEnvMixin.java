package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native WorldGenRegion.getCurrentDifficultyAt: moon factor from {@code visual/moon_phase} at the position. */
@Mixin(WorldGenRegion.class)
public abstract class WorldGenRegionMoonEnvMixin {
    @WrapOperation(method = "getCurrentDifficultyAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getMoonBrightness()F"))
    private float vbparity$moonAtPos(ServerLevel level, Operation<Float> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : DimensionType.MOON_BRIGHTNESS_PER_PHASE[system.getValue(EnvAttributes.MOON_PHASE, pos).index()];
    }
}
