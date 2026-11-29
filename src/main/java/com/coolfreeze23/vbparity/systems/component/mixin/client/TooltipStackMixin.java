package com.coolfreeze23.vbparity.systems.component.mixin.client;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the {@code tooltip_style} of the stack whose tooltip GuiGraphics is drawing (render thread only). */
@Mixin(GuiGraphics.class)
public abstract class TooltipStackMixin {
    @Shadow
    private ItemStack tooltipStack;

    @Inject(method = "renderTooltipInternal", at = @At("HEAD"))
    private void vbp$captureStyle(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner,
                                  CallbackInfo ci) {
        com.coolfreeze23.vbparity.systems.component.client.TooltipStyleState.style = NativeComponents.get(this.tooltipStack, NativeComponents.TOOLTIP_STYLE);
    }

    @Inject(method = "renderTooltipInternal", at = @At("RETURN"))
    private void vbp$clearStyle(Font font, List<ClientTooltipComponent> components, int x, int y, ClientTooltipPositioner positioner,
                                CallbackInfo ci) {
        com.coolfreeze23.vbparity.systems.component.client.TooltipStyleState.style = null;
    }
}
