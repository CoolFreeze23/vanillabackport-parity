package com.coolfreeze23.vbparity.vui.mixin.client.menu;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder;
import net.minecraft.client.gui.screens.inventory.ItemCombinerScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.SmithingMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native SmithingScreen.hasRecipeError reads the menu's server flag. Used once the server has sent it (a server with
 * this add-on); against other servers the 1.21.1 local check stays.
 */
@Mixin(SmithingScreen.class)
public abstract class SmithingScreenErrorMixin extends ItemCombinerScreen<SmithingMenu> {
    protected SmithingScreenErrorMixin(SmithingMenu menu, Inventory inventory, Component title, ResourceLocation background) {
        super(menu, inventory, title, background);
    }

    @Inject(method = "hasRecipeError", at = @At("HEAD"), cancellable = true)
    private void vbp$serverFlag(CallbackInfoReturnable<Boolean> cir) {
        SmithingErrorHolder holder = (SmithingErrorHolder) this.menu;
        if (NativeMenus.on() && holder.vbp$hasServerRecipeError()) {
            cir.setReturnValue(holder.vbp$hasRecipeError());
        }
    }
}
