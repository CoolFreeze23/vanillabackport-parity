package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.GameModeCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-27: native {@code /gamemode} on the singleplayer host also sets the default game mode of the world, before the change. */
@Mixin(GameModeCommand.class)
public abstract class GameModeDefaultMixin {
    @WrapOperation(method = "setMode", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;setGameMode(Lnet/minecraft/world/level/GameType;)Z"))
    private static boolean vbp$setDefault(ServerPlayer player, GameType type, Operation<Boolean> original) {
        MinecraftServer server = player.getServer();
        if (ParityConfig.NATIVE_GAMEMODE_DEFAULT.get() && server != null && (server.isSingleplayerOwner(player.getGameProfile()) || com.coolfreeze23.vbparity.systems.command.NativeCommands.testOwner == player)) {
            server.setDefaultGameType(type);
        }
        return original.call(player, type);
    }
}
