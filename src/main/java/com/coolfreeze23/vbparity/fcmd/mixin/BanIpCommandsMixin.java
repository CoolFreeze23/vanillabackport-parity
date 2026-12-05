package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.NativeBans;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.BanIpCommands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.IpBanList;
import net.minecraft.server.players.IpBanListEntry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-09 (2) / 24: native /ban-ip feedback shows the entry's reason message (the translated default when it has none). */
@Mixin(BanIpCommands.class)
public abstract class BanIpCommandsMixin {
    @Shadow
    @Final
    private static SimpleCommandExceptionType ERROR_ALREADY_BANNED;

    @Inject(method = "banIp", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeBanIp(CommandSourceStack source, String ip, @Nullable Component reason, CallbackInfoReturnable<Integer> cir)
        throws CommandSyntaxException {
        if (!NativeBans.on()) {
            return;
        }
        IpBanList list = source.getServer().getPlayerList().getIpBans();
        if (list.isBanned(ip)) {
            throw ERROR_ALREADY_BANNED.create();
        }
        List<ServerPlayer> players = source.getServer().getPlayerList().getPlayersWithAddress(ip);
        IpBanListEntry entry = new IpBanListEntry(ip, null, source.getTextName(), null, reason == null ? null : reason.getString());
        list.add(entry);
        source.sendSuccess(() -> Component.translatable("commands.banip.success", ip, NativeBans.reasonMessage(entry)), true);
        if (!players.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.banip.info", players.size(), EntitySelector.joinNames(players)), true);
        }
        for (ServerPlayer player : players) {
            player.connection.disconnect(Component.translatable("multiplayer.disconnect.ip_banned"));
        }
        cir.setReturnValue(players.size());
    }
}
