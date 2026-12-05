package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.NativeBans;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.BanListCommands;
import net.minecraft.server.players.BanListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-09 (2) / 24: native /banlist entries show the reason message (the translated default when there is none). */
@Mixin(BanListCommands.class)
public abstract class BanListCommandsMixin {
    @Inject(method = "showList", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeList(CommandSourceStack source, Collection<? extends BanListEntry<?>> entries, CallbackInfoReturnable<Integer> cir) {
        if (!NativeBans.on()) {
            return;
        }
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.banlist.none"), false);
        } else {
            source.sendSuccess(() -> Component.translatable("commands.banlist.list", entries.size()), false);
            for (BanListEntry<?> entry : entries) {
                source.sendSuccess(() -> Component.translatable("commands.banlist.entry", entry.getDisplayName(), entry.getSource(), NativeBans.reasonMessage(entry)), false);
            }
        }
        cir.setReturnValue(entries.size());
    }
}
