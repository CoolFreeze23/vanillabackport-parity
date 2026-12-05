package com.coolfreeze23.vbparity.ldata.mixin.client;

import com.coolfreeze23.vbparity.ldata.QuietAdvancements;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.multiplayer.ClientAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DATA-A02: a quiet advancement update (native {@code showAdvancements = false}) adds no toasts; the rest of the update runs as usual. */
@Mixin(ClientAdvancements.class)
public abstract class ClientAdvancementsQuietMixin {
    @WrapOperation(method = "update(Lnet/minecraft/network/protocol/game/ClientboundUpdateAdvancementsPacket;)V", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/toasts/ToastComponent;addToast(Lnet/minecraft/client/gui/components/toasts/Toast;)V"))
    private void vbp$quietToast(ToastComponent toasts, Toast toast, Operation<Void> original) {
        if (!QuietAdvancements.applyingQuietly) {
            original.call(toasts, toast);
        }
    }
}
