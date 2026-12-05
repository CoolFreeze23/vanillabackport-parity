package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ChatRestrictions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-CLIENTUI-06: native {@code Gui.openChatScreen} always opens the chat; restrictions are shown inside it. */
@Mixin(Minecraft.class)
public abstract class MinecraftOpenChatFnetMixin {
    @WrapOperation(method = "openChatScreen", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Minecraft$ChatStatus;isChatAllowed(Z)Z"))
    private boolean vbp$alwaysOpen(Minecraft.ChatStatus status, boolean localServer, Operation<Boolean> original) {
        return ChatRestrictions.on() || original.call(status, localServer);
    }
}
