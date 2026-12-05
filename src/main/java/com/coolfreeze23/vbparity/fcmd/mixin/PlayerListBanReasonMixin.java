package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.NativeBans;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import java.net.SocketAddress;
import java.util.Arrays;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.players.BanListEntry;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-24: the ban kick screen shows the entry's reason message (the translated default when it has none). */
@Mixin(PlayerList.class)
public abstract class PlayerListBanReasonMixin {
    @WrapOperation(method = "canPlayerLogin", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent vbp$reasonMessage(String key, Object[] args, Operation<MutableComponent> original, SocketAddress address, GameProfile profile) {
        if (NativeBans.on() && args.length == 1) {
            PlayerList self = (PlayerList) (Object) this;
            BanListEntry<?> entry = null;
            if ("multiplayer.disconnect.banned.reason".equals(key)) {
                entry = self.getBans().get(profile);
            } else if ("multiplayer.disconnect.banned_ip.reason".equals(key)) {
                entry = self.getIpBans().get(address);
            }
            if (entry != null) {
                Object[] replaced = Arrays.copyOf(args, 1);
                replaced[0] = NativeBans.reasonMessage(entry);
                return original.call(key, replaced);
            }
        }
        return original.call(key, args);
    }
}
