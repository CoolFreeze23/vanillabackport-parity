package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.vworld.PerDimensionBorder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** WORLD-22: a player joining or changing dimension gets that dimension's own border (native sendLevelInfo). */
@Mixin(PlayerList.class)
public abstract class PlayerListBorderMixin {
    @WrapOperation(method = "sendLevelInfo", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/MinecraftServer;overworld()Lnet/minecraft/server/level/ServerLevel;"))
    private ServerLevel vbp$ownBorder(MinecraftServer server, Operation<ServerLevel> original, ServerPlayer player, ServerLevel level) {
        return PerDimensionBorder.on() ? level : original.call(server);
    }
}
