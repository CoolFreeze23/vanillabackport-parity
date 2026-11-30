package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.menu.NativeGameRules;
import com.coolfreeze23.vbparity.vui.screen.world.WorldOptionsScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native OptionsScreen: in a world (singleplayer or multiplayer) the button next to FOV is "World Options...", which
 * holds the difficulty; on the title screen it stays "Online...".
 */
@Mixin(OptionsScreen.class)
public abstract class OptionsScreenWorldOptionsMixin extends Screen {
    protected OptionsScreenWorldOptionsMixin(Component title) {
        super(title);
    }

    @Inject(method = "createOnlineButton", at = @At("HEAD"), cancellable = true)
    private void vbp$worldOptions(CallbackInfoReturnable<LayoutElement> cir) {
        if (NativeGameRules.on() && this.minecraft.level != null) {
            cir.setReturnValue(Button.builder(Component.translatable("options.worldOptions.button"),
                b -> this.minecraft.setScreen(new WorldOptionsScreen(this, this.minecraft.level))).build());
        }
    }
}
