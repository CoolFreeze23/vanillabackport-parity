package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.Frogspawn;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.TryLaySpawnOnWaterNearLand;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-GW-14: frogs lay spawn next to land on what the native supports_frogspawn tags allow. */
@Mixin(TryLaySpawnOnWaterNearLand.class)
public abstract class FrogLaySpawnTagMixin {
    @WrapOperation(method = "lambda$create$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/world/level/material/Fluid;)Z"))
    private static boolean vbp$tags(FluidState state, Fluid fluid, Operation<Boolean> original,
                                    @Local(argsOnly = true) ServerLevel level, @Local(ordinal = 1) BlockPos pos) {
        return ParityConfig.NATIVE_MOB_DATA.get() ? Frogspawn.supports(level, pos) : original.call(state, fluid);
    }
}
