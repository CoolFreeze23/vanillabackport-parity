package com.coolfreeze23.vbparity.systems.time.mixin.client;

import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * SYS-21 client: with tick-based border time the lerp speed is blocks per tick and the warning time is ticks, so the
 * vignette's moving-border distance is {@code lerpSpeed * warningTime} (native Hud), without 1.21.1's ms factor.
 */
@Mixin(Gui.class)
public abstract class GuiBorderVignetteMixin {
    @ModifyConstant(method = "renderVignette", constant = @Constant(doubleValue = 1000.0))
    private double vbp$tickWarning(double factor) {
        return WorldBorderTicks.clientTicks() ? 1.0 : factor;
    }
}
