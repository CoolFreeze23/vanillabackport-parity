package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.engine.EngineClock;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-A01: with the clock advanced before the levels, {@code tickTime} only advances the game time and scheduled events.
 * ENG-A03: native ServerLevel.tick ticks every ServerPlayer, whether or not its chunk is entity-ticking.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelEngineMixin {
    @WrapWithCondition(method = "tickTime", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setDayTime(J)V"))
    private boolean vbp$dayTimeMovedToClocks(ServerLevel level, long time) {
        return !EngineClock.on();
    }

    @ModifyExpressionValue(method = "lambda$tick$2", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/DistanceManager;inEntityTickingRange(J)Z"))
    private boolean vbp$playersAlwaysTick(boolean ticking, @Local(argsOnly = true) Entity entity) {
        return ticking || entity instanceof ServerPlayer && ParityConfig.on(ParityConfig.NATIVE_PLAYERS_ALWAYS_TICK);
    }
}
