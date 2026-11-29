package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.FireSpread;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-04: fire only spreads, ages and burns out near a player ({@code fire_spread_radius_around_player}). The reschedule stays outside. */
@Mixin(FireBlock.class)
public abstract class FireBlockSpreadMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$nearPlayer(GameRules rules, GameRules.Key<GameRules.BooleanValue> key, Operation<Boolean> original,
                                   @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
        return original.call(rules, key) && FireSpread.canSpreadFireAround(level, pos);
    }
}
