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
import com.blackgear.vanillabackport.common.level.blocks.CreakingHeartBlock;

/**
 * Native creaking hearts: awake, idle sound and protector kept while {@code gameplay/creaking_active} holds at the heart
 * (day timeline: 12600..23400, overworld only), in place of VB's "natural night". VB's "work during the day" option still
 * applies on top, as before.
 */
@Mixin(CreakingHeartBlock.class)
public abstract class CreakingHeartBlockEnvMixin {
    @WrapOperation(method = "animateTick", at = @At(value = "INVOKE", target = "Lcom/blackgear/vanillabackport/core/util/WorldUtilities$EnvironmentUtils;isNaturalNight(Lnet/minecraft/world/level/Level;)Z"))
    private boolean vbparity$creakingActive(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : system.getValue(EnvAttributes.CREAKING_ACTIVE, pos);
    }

    @WrapOperation(method = "updateState", at = @At(value = "INVOKE", target = "Lcom/blackgear/vanillabackport/core/util/WorldUtilities$EnvironmentUtils;isNaturalNight(Lnet/minecraft/world/level/Level;)Z"))
    private static boolean vbparity$creakingActiveS(Level level, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? original.call(level) : system.getValue(EnvAttributes.CREAKING_ACTIVE, pos);
    }
}
