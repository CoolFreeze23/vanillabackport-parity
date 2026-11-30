package com.coolfreeze23.vbparity.vui.mixin.client.screen.adv;

import com.coolfreeze23.vbparity.vui.screen.NativeAdvancementTab;
import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import java.util.Map;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 AdvancementTab.tick / extractTooltips: the hovered widget and the dimming fade change once per client
 * tick (+0.06 up to 0.3 while hovering, -0.12 otherwise) instead of once per frame (+0.02 / -0.04), so the dim no
 * longer depends on the frame rate; drawing only shows the widget the last tick found.
 */
@Mixin(AdvancementTab.class)
public abstract class AdvancementTabNativeMixin implements NativeAdvancementTab {
    @Shadow
    @Final
    private Map<AdvancementHolder, AdvancementWidget> widgets;
    @Shadow
    private double scrollX;
    @Shadow
    private double scrollY;
    @Shadow
    private float fade;
    @Shadow
    private int minX;
    @Shadow
    private int maxX;
    @Shadow
    private int minY;
    @Shadow
    private int maxY;

    @Unique
    @Nullable
    private AdvancementWidget vbp$hovered;

    @Override
    public void vbp$tick(int relativeMouseX, int relativeMouseY) {
        boolean hovering = false;
        if (relativeMouseX > 0 && relativeMouseX < 234 && relativeMouseY > 0 && relativeMouseY < 113) {
            int intScrollX = Mth.floor(this.scrollX);
            int intScrollY = Mth.floor(this.scrollY);
            for (AdvancementWidget widget : this.widgets.values()) {
                if (widget.isMouseOver(intScrollX, intScrollY, relativeMouseX, relativeMouseY)) {
                    hovering = true;
                    this.vbp$hovered = widget;
                    break;
                }
            }
        }
        if (hovering) {
            this.fade = Mth.clamp(this.fade + 0.06F, 0.0F, 0.3F);
        } else {
            this.fade = Mth.clamp(this.fade - 0.12F, 0.0F, 1.0F);
            this.vbp$hovered = null;
        }
    }

    @Override
    public boolean vbp$canScrollHorizontally() {
        return this.maxX - this.minX > 234;
    }

    @Override
    public boolean vbp$canScrollVertically() {
        return this.maxY - this.minY > 113;
    }

    @Inject(method = "drawTooltips", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTooltips(GuiGraphics graphics, int mouseX, int mouseY, int width, int height, CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, -200.0F);
        graphics.fill(0, 0, 234, 113, Mth.floor(this.fade * 255.0F) << 24);
        if (this.vbp$hovered != null) {
            this.vbp$hovered.drawHover(graphics, Mth.floor(this.scrollX), Mth.floor(this.scrollY), this.fade, width, height);
        }
        graphics.pose().popPose();
    }
}
