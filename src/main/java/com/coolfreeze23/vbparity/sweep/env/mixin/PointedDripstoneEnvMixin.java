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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.PointedDripstoneBlock;

/**
 * Native PointedDripstoneBlock: mud above the root drips water unless {@code gameplay/water_evaporates} holds there, and a
 * stalactite with nothing above drips the {@code visual/default_dripstone_particle} (1.21.1 picks lava by ultrawarm; the
 * lava particle maps to the lava drip, any other to the water drip, the only two drips 1.21.1 has).
 */
@Mixin(PointedDripstoneBlock.class)
public abstract class PointedDripstoneEnvMixin {
    @WrapOperation(method = "lambda$getFluidAboveStalactite$11", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ultraWarm()Z"))
    private static boolean vbparity$mudEvaporates(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) Level level,
                                                  @Local(ordinal = 1) BlockPos abovePos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(type) : system.getValue(EnvAttributes.WATER_EVAPORATES, abovePos);
    }

    @WrapOperation(method = "getDripFluid", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;ultraWarm()Z"))
    private static boolean vbparity$defaultDrip(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) Level level) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(type)
                : system.getDimensionValue(EnvAttributes.DEFAULT_DRIPSTONE_PARTICLE).getType() == ParticleTypes.DRIPPING_DRIPSTONE_LAVA;
    }
}
