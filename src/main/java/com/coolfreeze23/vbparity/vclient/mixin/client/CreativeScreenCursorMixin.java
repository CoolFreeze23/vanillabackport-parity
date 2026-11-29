package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * CL-13: native creative-inventory cursors: the hand over an unselected tab (inside its 26x32 box) and over the scroll
 * bar (north-south resize while scrolling; "not allowed" when the tab can not scroll).
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenCursorMixin {
    @Shadow
    private static CreativeModeTab selectedTab;
    @Shadow
    private boolean scrolling;
    @Shadow
    private net.neoforged.neoforge.client.gui.CreativeTabsScreenPage currentPage;

    @Shadow
    protected abstract boolean insideScrollbar(double mouseX, double mouseY);

    @Shadow
    protected abstract boolean canScroll();

    @Shadow
    protected abstract int getTabX(CreativeModeTab tab);

    @Inject(method = "renderBg", at = @At("TAIL"))
    private void vbp$cursor(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
        var screen = (com.coolfreeze23.vbparity.vclient.mixin.client.ContainerScreenAccessor) this;
        for (CreativeModeTab tab : this.currentPage.getVisibleTabs()) {
            if (tab == selectedTab) {
                continue;
            }
            int x = screen.vbp$leftPos() + this.getTabX(tab);
            int y = screen.vbp$topPos() - (this.currentPage.isTop(tab) ? 28 : -(screen.vbp$imageHeight() - 4));
            if (mouseX > x && mouseY > y && mouseX < x + 26 && mouseY < y + 32) {
                NativeCursor.request(NativeCursor.POINTING_HAND);
            }
        }
        if (this.insideScrollbar(mouseX, mouseY)) {
            NativeCursor.request(this.canScroll() ? (this.scrolling ? NativeCursor.RESIZE_NS : NativeCursor.POINTING_HAND) : NativeCursor.NOT_ALLOWED);
        }
    }
}
