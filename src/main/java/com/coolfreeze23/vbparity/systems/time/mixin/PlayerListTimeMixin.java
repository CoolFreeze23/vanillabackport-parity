package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-21/22 in PlayerList.sendLevelInfo: tell the client the world-border time unit before the border is initialised,
 * and send a paused overworld clock as a stopped daylight cycle.
 */
@Mixin(PlayerList.class)
public abstract class PlayerListTimeMixin {
    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(method = "sendLevelInfo", at = @At("HEAD"))
    private void vbp$sendBorderMode(ServerPlayer player, ServerLevel level, CallbackInfo ci) {
        WorldBorderTicks.sendMode(player);
    }

    @ModifyExpressionValue(method = "sendLevelInfo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean vbp$pausedClock(boolean advance) {
        return advance && !ServerClocks.overworldPaused(this.server);
    }
}
