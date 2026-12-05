package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-CLIENTUI-10: native LevelLoadingScreen. Over the same chunk map, "Loading terrain..." at
 * {@code yCenter - radius * 2 - 27} and a 200x2 progress bar 12 px below it (black track, green fill of the progress
 * smoothed by 0.2 per tick) instead of the "47%" line; "Ready to play" is narrated when the screen closes (1.21.1:
 * "Done"). The progress narration every 2 s stays.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenNativeMixin extends Screen {
    @Unique
    private static final Component VBP_DOWNLOADING_TERRAIN = Component.translatable("multiplayer.downloadingTerrain");
    @Unique
    private static final Component VBP_READY_TO_PLAY = Component.translatable("narrator.ready_to_play");

    @Shadow
    @Final
    private StoringChunkProgressListener progressListener;

    @Unique
    private float vbp$smoothedProgress;

    protected LevelLoadingScreenNativeMixin(Component title) {
        super(title);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = Mth.clamp(this.progressListener.getProgress(), 0, 100) / 100.0F;
        this.vbp$smoothedProgress = this.vbp$smoothedProgress + (progress - this.vbp$smoothedProgress) * 0.2F;
    }

    @WrapOperation(method = "render",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
    private void vbp$nativeTitleAndBar(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Void> original) {
        if (!FuiSwitches.screens()) {
            original.call(graphics, font, text, x, y, color);
            return;
        }
        int radius = (this.progressListener.getDiameter() - 1) / 2;
        int textTop = this.height / 2 - radius * 2 - 9 * 3;
        graphics.drawCenteredString(font, VBP_DOWNLOADING_TERRAIN, x, textTop, -1);
        int left = x - 100;
        int top = textTop + 9 + 3;
        graphics.fill(left, top, left + 200, top + 2, -16777216);
        graphics.fill(left, top, left + Math.round(this.vbp$smoothedProgress * 200.0F), top + 2, -16711936);
    }

    @Inject(method = "removed", at = @At("HEAD"), cancellable = true)
    private void vbp$readyToPlay(CallbackInfo ci) {
        if (FuiSwitches.screens()) {
            ci.cancel();
            this.minecraft.getNarrator().sayNow(VBP_READY_TO_PLAY);
        }
    }
}
