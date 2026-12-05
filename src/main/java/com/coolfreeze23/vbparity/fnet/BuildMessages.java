package com.coolfreeze23.vbparity.fnet;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** FIN-SERVER-32: native {@code ServerPlayer.sendBuildLimitMessage} / {@code sendSpawnProtectionMessage} (action bar, red). */
public final class BuildMessages {
    private BuildMessages() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_BUILD_MESSAGES);
    }

    public static void sendBuildLimit(ServerPlayer player, boolean tooHigh, int limit) {
        player.sendSystemMessage(Component.translatable(tooHigh ? "build.tooHigh" : "build.tooLow", limit).withStyle(ChatFormatting.RED), true);
    }

    public static void sendSpawnProtection(ServerPlayer player, BlockPos pos) {
        player.sendSystemMessage(Component.translatable("build.spawn_protection", pos.toShortString()).withStyle(ChatFormatting.RED), true);
    }
}
