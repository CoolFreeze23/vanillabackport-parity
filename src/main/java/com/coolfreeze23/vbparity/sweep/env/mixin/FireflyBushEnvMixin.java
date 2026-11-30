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
import com.blackgear.vanillabackport.common.level.blocks.FireflyBushBlock;

/** Native FireflyBushBlock.animateTick: the idle sound plays while {@code audio/firefly_bush_sounds} holds at the bush. */
@Mixin(FireflyBushBlock.class)
public abstract class FireflyBushEnvMixin {
    @WrapOperation(method = "animateTick", at = @At(value = "INVOKE", target = "Lcom/blackgear/vanillabackport/core/util/WorldUtilities$EnvironmentUtils;isNaturalNight(Lnet/minecraft/world/level/Level;)Z", ordinal = 0))
    private boolean vbparity$fireflySounds(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : system.getValue(EnvAttributes.FIREFLY_BUSH_SOUNDS, pos);
    }
}
