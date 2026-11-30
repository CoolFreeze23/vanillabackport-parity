package com.coolfreeze23.vbparity.vui.mixin.client.screen.adv;

import com.coolfreeze23.vbparity.vclient.NativeCursor;
import com.coolfreeze23.vbparity.vui.screen.NativeAdvancementTab;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 AdvancementsScreen: the selected tab's hover and fade tick once per client tick (with the mouse
 * position), and while dragging the tab the cursor shows the directions it can scroll (move / left-right / up-down);
 * other tabs show a pointing hand.
 */
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenNativeMixin extends Screen {
    @Shadow
    @Nullable
    private AdvancementTab selectedTab;
    @Shadow
    private boolean isScrolling;
    @Shadow
    @org.spongepowered.asm.mixin.Final
    private java.util.Map<net.minecraft.advancements.AdvancementHolder, AdvancementTab> tabs;
    @Shadow
    private static int tabPage;

    protected AdvancementsScreenNativeMixin(Component title) {
        super(title);
    }

    @Override
    public void tick() {
        super.tick();
        if (NativeScreens.on() && this.selectedTab != null) {
            var window = this.minecraft.getWindow();
            int mouseX = (int) (this.minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth());
            int mouseY = (int) (this.minecraft.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight());
            int leftPos = (this.width - 252) / 2;
            int topPos = (this.height - 140) / 2;
            ((NativeAdvancementTab) this.selectedTab).vbp$tick(mouseX - leftPos - 9, mouseY - topPos - 18);
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/advancements/AdvancementsScreen;renderTooltips(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"))
    private void vbp$scrollCursor(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        // Native AdvancementTab.extractTab: a pointing hand over another tab of the shown page.
        int left = (this.width - 252) / 2;
        int top = (this.height - 140) / 2;
        for (AdvancementTab tab : this.tabs.values()) {
            if (tab != this.selectedTab && tab.getPage() == tabPage && tab.isMouseOver(left, top, mouseX, mouseY)) {
                NativeCursor.request(NativeCursor.POINTING_HAND);
            }
        }
        if (this.isScrolling && this.selectedTab != null) {
            NativeAdvancementTab tab = (NativeAdvancementTab) this.selectedTab;
            if (tab.vbp$canScrollHorizontally() && tab.vbp$canScrollVertically()) {
                NativeCursor.request(NativeCursor.RESIZE_ALL);
            } else if (tab.vbp$canScrollHorizontally()) {
                NativeCursor.request(NativeCursor.RESIZE_EW);
            } else if (tab.vbp$canScrollVertically()) {
                NativeCursor.request(NativeCursor.RESIZE_NS);
            }
        }
    }
}
