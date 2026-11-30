package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.blackgear.vanillabackport.common.level.blocks.EyeblossomPotBlock;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native FlowerPotBlock.randomTick for a potted eyeblossom: no "natural dimension" gate, and the new state is
 * {@code gameplay/eyeblossom_open} at the pot (default: keep the current state).
 */
@Mixin(EyeblossomPotBlock.class)
public abstract class EyeblossomPotEnvMixin {
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;natural()Z"))
    private boolean vbparity$noNaturalGate(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) ServerLevel level) {
        return EnvRuntime.system(level) != null || original.call(type);
    }

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE",
            target = "Lcom/blackgear/vanillabackport/core/util/WorldUtilities$EnvironmentUtils;isNaturalNight(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbparity$eyeblossomOpen(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos,
                                            @Local(ordinal = 0) boolean isOpen) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : system.getValue(EnvAttributes.EYEBLOSSOM_OPEN, pos).toBoolean(isOpen);
    }
}
