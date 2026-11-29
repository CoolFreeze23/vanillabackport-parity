package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * CL-14: native world-border vignette (Hud.extractVignette). The warning tint blends from the normal vignette
 * {@code (b, b, b)} to {@code (0, 1, 1)} as the warning strength rises, instead of jumping to {@code (0, f, f)}; and a
 * moving border warns at the distance it covers in {@code warningTime} ticks (native lerp speed is blocks per tick),
 * not in {@code warningTime} seconds. 1.21.1 lerp speed is blocks per millisecond and the expression multiplies it by
 * 1000, so the speed is scaled by 50 / 1000.
 */
@Mixin(Gui.class)
public abstract class GuiBorderVignetteMixin {
    @Shadow
    public float vignetteBrightness;

    @ModifyExpressionValue(method = "renderVignette", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/border/WorldBorder;getLerpSpeed()D"))
    private double vbp$perTickLerpSpeed(double perMillisecond) {
        // With SYS-21's tick-based border (systems/time) the speed is already per tick and that mixin drops the x1000.
        return ParityConfig.NATIVE_BORDER_VIGNETTE.get() && !com.coolfreeze23.vbparity.systems.time.WorldBorderTicks.clientTicks()
            ? perMillisecond * 0.05 : perMillisecond;
    }

    @WrapOperation(method = "renderVignette", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/gui/GuiGraphics;setColor(FFFF)V"))
    private void vbp$blendedWarning(GuiGraphics graphics, float r, float g, float b, float a, Operation<Void> original) {
        if (!ParityConfig.NATIVE_BORDER_VIGNETTE.get()) {
            original.call(graphics, r, g, b, a);
            return;
        }
        float strength = g;
        float brightness = Mth.clamp(this.vignetteBrightness, 0.0F, 1.0F);
        float red = brightness * (1.0F - strength);
        float greenBlue = brightness + (1.0F - brightness) * strength;
        original.call(graphics, red, greenBlue, greenBlue, a);
    }
}
