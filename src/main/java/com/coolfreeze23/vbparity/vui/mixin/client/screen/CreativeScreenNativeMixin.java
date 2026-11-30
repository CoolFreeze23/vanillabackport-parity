package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native creative inventory: the scroller shows the disabled sprite while the tab has no more items than fit (NeoForge
 * replaced vanilla's `canScroll() ? scroller : scroller_disabled` with the tab's sprite), and tab icons are drawn
 * without item decorations.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenNativeMixin {
    @Shadow
    protected abstract boolean canScroll();

    @WrapOperation(method = "renderBg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/CreativeModeTab;getScrollerSprite()Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation vbp$disabledScroller(CreativeModeTab tab, Operation<ResourceLocation> original) {
        ResourceLocation sprite = original.call(tab);
        if (NativeScreens.on() && NativeScreens.CREATIVE_SCROLLER.equals(sprite) && !this.canScroll()) {
            return NativeScreens.CREATIVE_SCROLLER_DISABLED;
        }
        return sprite;
    }

    @WrapOperation(method = "renderTabButton", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V"))
    private void vbp$noTabDecorations(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, Operation<Void> original) {
        if (!NativeScreens.on()) {
            original.call(graphics, font, stack, x, y);
        }
    }
}
