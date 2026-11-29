package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.FireSpread;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-04: lava only ignites near a player; the check comes before any random draw, as natively. */
@Mixin(LavaFluid.class)
public abstract class LavaFluidSpreadMixin {
    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$nearPlayer(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original,
                                   @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return original.call(rules, key) && FireSpread.canSpreadFireAround(level, pos);
    }
}
