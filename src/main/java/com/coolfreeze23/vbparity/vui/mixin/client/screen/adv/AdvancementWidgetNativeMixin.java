package com.coolfreeze23.vbparity.vui.mixin.client.screen.adv;

import com.coolfreeze23.vbparity.vui.screen.NativeScreens;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementWidgetType;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 AdvancementWidget: the title wraps at 163 px instead of being cut (title bar 9 px per line + 17), the
 * box is at least 80 px of title wide, the description is drawn with a shadow in its own colour right under the title
 * bar, and the title bar sits centred on the 26 px frame.
 */
@Mixin(AdvancementWidget.class)
public abstract class AdvancementWidgetNativeMixin {
    @Shadow
    @Final
    private static ResourceLocation TITLE_BOX_SPRITE;
    @Shadow
    @Final
    private AdvancementTab tab;
    @Shadow
    @Final
    private DisplayInfo display;
    @Shadow
    @Final
    @Mutable
    private int width;
    @Shadow
    @Final
    @Mutable
    private List<FormattedCharSequence> description;
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    @Nullable
    private AdvancementProgress progress;
    @Shadow
    @Final
    private int x;
    @Shadow
    @Final
    private int y;

    @Shadow
    protected abstract int getMaxProgressWidth();

    @Shadow
    protected abstract List<FormattedText> findOptimalLines(Component component, int maxWidth);

    @Unique
    private List<FormattedCharSequence> vbp$titleLines;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$nativeLayout(AdvancementTab tab, Minecraft minecraft, AdvancementNode node, DisplayInfo display, CallbackInfo ci) {
        this.vbp$titleLines = minecraft.font.split(display.getTitle(), 163);
        if (!NativeScreens.on()) {
            return;
        }
        int titleWidth = Math.max(this.vbp$titleLines.stream().mapToInt(minecraft.font::width).max().orElse(0), 80);
        int longestDescLine = 29 + titleWidth + this.getMaxProgressWidth();
        this.description = Language.getInstance().getVisualOrder(this.findOptimalLines(
            ComponentUtils.mergeStyles(display.getDescription().copy(), Style.EMPTY.withColor(display.getType().getChatColor())), longestDescLine));
        for (FormattedCharSequence line : this.description) {
            longestDescLine = Math.max(longestDescLine, minecraft.font.width(line));
        }
        this.width = longestDescLine + 3 + 5;
    }

    /** Native AdvancementWidget.extractHover. */
    @Inject(method = "drawHover", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeHover(GuiGraphics graphics, int xo, int yo, float fade, int screenxo, int screenyo, CallbackInfo ci) {
        if (!NativeScreens.on()) {
            return;
        }
        ci.cancel();
        Font font = this.minecraft.font;
        int titleBarHeight = 9 * this.vbp$titleLines.size() + 9 + 8;
        int titleTop = yo + this.y + (26 - titleBarHeight) / 2;
        int titleBarBottom = titleTop + titleBarHeight;
        int descriptionTextHeight = this.description.size() * 9;
        int descriptionHeight = 6 + descriptionTextHeight;
        boolean leftSide = screenxo + xo + this.x + this.width + 26 >= this.tab.getScreen().width;
        Component progressText = this.progress == null ? null : this.progress.getProgressText();
        int progressWidth = progressText == null ? 0 : font.width(progressText);
        boolean topSide = titleBarBottom + descriptionHeight >= 113;
        float amount = this.progress == null ? 0.0F : this.progress.getPercent();
        int firstHalfWidth = Mth.floor(amount * this.width);
        AdvancementWidgetType firstHalf;
        AdvancementWidgetType secondHalf;
        AdvancementWidgetType iconFrame;
        if (amount >= 1.0F) {
            firstHalfWidth = this.width / 2;
            firstHalf = AdvancementWidgetType.OBTAINED;
            secondHalf = AdvancementWidgetType.OBTAINED;
            iconFrame = AdvancementWidgetType.OBTAINED;
        } else if (firstHalfWidth < 2) {
            firstHalfWidth = this.width / 2;
            firstHalf = AdvancementWidgetType.UNOBTAINED;
            secondHalf = AdvancementWidgetType.UNOBTAINED;
            iconFrame = AdvancementWidgetType.UNOBTAINED;
        } else if (firstHalfWidth > this.width - 2) {
            firstHalfWidth = this.width / 2;
            firstHalf = AdvancementWidgetType.OBTAINED;
            secondHalf = AdvancementWidgetType.OBTAINED;
            iconFrame = AdvancementWidgetType.UNOBTAINED;
        } else {
            firstHalf = AdvancementWidgetType.OBTAINED;
            secondHalf = AdvancementWidgetType.UNOBTAINED;
            iconFrame = AdvancementWidgetType.UNOBTAINED;
        }
        int secondBarWidth = this.width - firstHalfWidth;
        RenderSystem.enableBlend();
        int titleLeft = leftSide ? xo + this.x - this.width + 26 + 6 : xo + this.x;
        int backgroundHeight = titleBarHeight + descriptionHeight;
        if (!this.description.isEmpty()) {
            if (topSide) {
                graphics.blitSprite(TITLE_BOX_SPRITE, titleLeft, titleBarBottom - backgroundHeight, this.width, backgroundHeight);
            } else {
                graphics.blitSprite(TITLE_BOX_SPRITE, titleLeft, titleTop, this.width, backgroundHeight);
            }
        }
        if (firstHalf != secondHalf) {
            graphics.blitSprite(firstHalf.boxSprite(), 200, titleBarHeight, 0, 0, titleLeft, titleTop, firstHalfWidth, titleBarHeight);
            graphics.blitSprite(secondHalf.boxSprite(), 200, titleBarHeight, 200 - secondBarWidth, 0, titleLeft + firstHalfWidth, titleTop, secondBarWidth,
                titleBarHeight);
        } else {
            graphics.blitSprite(firstHalf.boxSprite(), titleLeft, titleTop, this.width, titleBarHeight);
        }
        graphics.blitSprite(iconFrame.frameSprite(this.display.getType()), xo + this.x + 3, yo + this.y, 26, 26);
        int descriptionLeft = titleLeft + 5;
        if (leftSide) {
            this.vbp$lines(graphics, this.vbp$titleLines, descriptionLeft, titleTop + 9, -1);
            if (progressText != null) {
                graphics.drawString(font, progressText, xo + this.x - progressWidth, titleTop + 9, -1);
            }
        } else {
            this.vbp$lines(graphics, this.vbp$titleLines, xo + this.x + 32, titleTop + 9, -1);
            if (progressText != null) {
                graphics.drawString(font, progressText, xo + this.x + this.width - progressWidth - 5, titleTop + 9, -1);
            }
        }
        if (topSide) {
            this.vbp$lines(graphics, this.description, descriptionLeft, titleTop - descriptionTextHeight + 1, -16711936);
        } else {
            this.vbp$lines(graphics, this.description, descriptionLeft, titleBarBottom, -16711936);
        }
        graphics.renderFakeItem(this.display.getIcon(), xo + this.x + 8, yo + this.y + 5);
    }

    @Unique
    private void vbp$lines(GuiGraphics graphics, List<FormattedCharSequence> lines, int x, int y, int color) {
        Font font = this.minecraft.font;
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(font, lines.get(i), x, y + i * 9, color);
        }
    }
}
