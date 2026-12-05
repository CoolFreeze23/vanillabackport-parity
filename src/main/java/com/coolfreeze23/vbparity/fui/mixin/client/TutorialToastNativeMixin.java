package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.coolfreeze23.vbparity.fui.client.TimedTutorialToast;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-CLIENTUI-05 (b, c): native 26.2 TutorialToast. The title (colour -11534256) and message are wrapped at 126 px,
 * the toast is {@code 7 + max(lines, 2) * 11 + 3} px tall (nine-sliced background), lines are centred in that space
 * and the progress bar sits 4 px above the bottom. A toast with a display time (the social interactions toast) takes
 * its progress from its visible time and hides itself after it.
 */
@Mixin(TutorialToast.class)
public abstract class TutorialToastNativeMixin implements TimedTutorialToast {
    @Shadow
    @Final
    private static ResourceLocation BACKGROUND_SPRITE;
    @Shadow
    @Final
    private TutorialToast.Icons icon;
    @Shadow
    @Final
    private Component title;
    @Shadow
    @Final
    @Nullable
    private Component message;
    @Shadow
    private Toast.Visibility visibility;
    @Shadow
    private long lastProgressTime;
    @Shadow
    private float lastProgress;
    @Shadow
    private float progress;
    @Shadow
    @Final
    private boolean progressable;

    @Unique
    @Nullable
    private List<FormattedCharSequence> vbp$lines;
    @Unique
    private int vbp$timeToDisplayMs;

    @Shadow
    public abstract void hide();

    @Override
    public void vbp$setTimeToDisplayMs(int ms) {
        this.vbp$timeToDisplayMs = ms;
    }

    @Unique
    private List<FormattedCharSequence> vbp$lines() {
        if (this.vbp$lines == null) {
            Font font = Minecraft.getInstance().font;
            List<FormattedCharSequence> lines = new ArrayList<>(2);
            lines.addAll(font.split(this.title.copy().withColor(-11534256), 126));
            if (this.message != null) {
                lines.addAll(font.split(this.message, 126));
            }
            this.vbp$lines = lines;
        }
        return this.vbp$lines;
    }

    @Unique
    private int vbp$contentHeight() {
        return Math.max(this.vbp$lines().size(), 2) * 11;
    }

    /** Native TutorialToast.height (1.21.1 uses the Toast default, 32). */
    public int height() {
        return FuiSwitches.screens() ? 7 + this.vbp$contentHeight() + 3 : 32;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeRender(GuiGraphics graphics, ToastComponent toasts, long visibleTime, CallbackInfoReturnable<Toast.Visibility> cir) {
        if (!FuiSwitches.screens()) {
            return;
        }
        float smoothed;
        if (this.vbp$timeToDisplayMs > 0) {
            this.progress = Math.min((float) visibleTime / this.vbp$timeToDisplayMs, 1.0F);
            smoothed = this.progress;
            if (visibleTime > this.vbp$timeToDisplayMs) {
                this.hide();
            }
        } else {
            smoothed = Mth.clampedLerp(this.lastProgress, this.progress, (float) (visibleTime - this.lastProgressTime) / 100.0F);
        }
        int height = this.height();
        Font font = toasts.getMinecraft().font;
        graphics.blitSprite(BACKGROUND_SPRITE, 0, 0, ((Toast) this).width(), height);
        this.icon.render(graphics, 6, 6);
        List<FormattedCharSequence> lines = this.vbp$lines();
        int textTop = 7 + (this.vbp$contentHeight() - lines.size() * 11) / 2;
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), 30, textTop + i * 11, -16777216, false);
        }
        if (this.progressable) {
            int barY = height - 4;
            graphics.fill(3, barY, 157, barY + 1, -1);
            int color = this.progress >= smoothed ? -16755456 : -11206656;
            graphics.fill(3, barY, (int) (3.0F + 154.0F * smoothed), barY + 1, color);
        }
        this.lastProgress = smoothed;
        this.lastProgressTime = visibleTime;
        cir.setReturnValue(this.visibility);
    }
}
