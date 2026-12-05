package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.NativeBans;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.BanPlayerCommands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-09 (2) / 24: native /ban feedback shows the entry's reason message (the translated default when it has none). */
@Mixin(BanPlayerCommands.class)
public abstract class BanPlayerCommandsMixin {
    @Shadow
    @Final
    private static SimpleCommandExceptionType ERROR_ALREADY_BANNED;

    @Inject(method = "banPlayers", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeBan(CommandSourceStack source, Collection<GameProfile> gameProfiles, @Nullable Component reason,
                                      CallbackInfoReturnable<Integer> cir) throws CommandSyntaxException {
        if (!NativeBans.on()) {
            return;
        }
        UserBanList list = source.getServer().getPlayerList().getBans();
        int count = 0;
        for (GameProfile profile : gameProfiles) {
            if (!list.isBanned(profile)) {
                UserBanListEntry entry = new UserBanListEntry(profile, null, source.getTextName(), null, reason == null ? null : reason.getString());
                list.add(entry);
                count++;
                source.sendSuccess(() -> Component.translatable("commands.ban.success", Component.literal(profile.getName()), NativeBans.reasonMessage(entry)), true);
                ServerPlayer player = source.getServer().getPlayerList().getPlayer(profile.getId());
                if (player != null) {
                    player.connection.disconnect(Component.translatable("multiplayer.disconnect.banned"));
                }
            }
        }
        if (count == 0) {
            throw ERROR_ALREADY_BANNED.create();
        }
        cir.setReturnValue(count);
    }
}
