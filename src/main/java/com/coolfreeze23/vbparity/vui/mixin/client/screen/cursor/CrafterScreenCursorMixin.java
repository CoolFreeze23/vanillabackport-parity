package com.coolfreeze23.vbparity.vui.mixin.client.screen.cursor;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.CrafterSlot;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native CrafterScreen.extractSlot: a pointing hand over any crafting-grid slot (clicking toggles it). */
@Mixin(CrafterScreen.class)
public abstract class CrafterScreenCursorMixin extends AbstractContainerScreen<CrafterMenu> {
    protected CrafterScreenCursorMixin(CrafterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void vbp$cursor(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        for (Slot slot : this.menu.slots) {
            if (slot instanceof CrafterSlot) {
                int x0 = this.leftPos + slot.x - 2;
                int y0 = this.topPos + slot.y - 2;
                if (mouseX > x0 && mouseY > y0 && mouseX < x0 + 19 && mouseY < y0 + 19) {
                    NativeCursor.request(NativeCursor.POINTING_HAND);
                }
            }
        }
    }
}
