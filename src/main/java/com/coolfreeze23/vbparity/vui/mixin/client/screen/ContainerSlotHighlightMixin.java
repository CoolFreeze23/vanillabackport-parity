package com.coolfreeze23.vbparity.vui.mixin.client.screen;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native AbstractContainerScreen slot highlight: the sprite container/slot_highlight_back (white, alpha 96, inner
 * 16x16) is drawn behind the hovered slot's item and container/slot_highlight_front (alpha 32) over it, instead of
 * 1.21.1's 50% white fill over the item.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerSlotHighlightMixin {
    @Shadow
    protected abstract boolean isHovering(Slot slot, double mouseX, double mouseY);

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlot(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;)V"))
    private void vbp$nativeHighlight(AbstractContainerScreen<?> screen, GuiGraphics graphics, Slot slot, Operation<Void> original,
                                     GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean highlight = NativeScreens.on() && slot.isHighlightable() && this.isHovering(slot, mouseX, mouseY);
        if (highlight) {
            RenderSystem.enableBlend();
            graphics.blitSprite(NativeScreens.SLOT_HIGHLIGHT_BACK, slot.x - 4, slot.y - 4, 24, 24);
            RenderSystem.disableBlend();
        }
        original.call(screen, graphics, slot);
        if (highlight) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 300.0F);
            RenderSystem.enableBlend();
            graphics.blitSprite(NativeScreens.SLOT_HIGHLIGHT_FRONT, slot.x - 4, slot.y - 4, 24, 24);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;IIF)V"))
    private void vbp$no1211Highlight(AbstractContainerScreen<?> screen, GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partialTick,
                                     Operation<Void> original) {
        if (!NativeScreens.on()) {
            original.call(screen, graphics, slot, mouseX, mouseY, partialTick);
        }
    }
}
