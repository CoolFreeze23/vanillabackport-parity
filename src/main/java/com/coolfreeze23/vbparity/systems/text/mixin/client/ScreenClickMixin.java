package com.coolfreeze23.vbparity.systems.text.mixin.client;

import com.coolfreeze23.vbparity.systems.text.NativeClickEvent;
import com.coolfreeze23.vbparity.systems.text.NativeClickHooks;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-28. A click on a show_dialog or custom text event goes to the dialog system's handler (chat, books, every screen). */
@Mixin({Screen.class, BookViewScreen.class})
public abstract class ScreenClickMixin {
    @Inject(method = "handleComponentClicked", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeClick(Style style, CallbackInfoReturnable<Boolean> cir) {
        if (style != null && !Screen.hasShiftDown() && style.getClickEvent() instanceof NativeClickEvent event) {
            NativeClickHooks.clientClick(event);
            cir.setReturnValue(true);
        }
    }
}
