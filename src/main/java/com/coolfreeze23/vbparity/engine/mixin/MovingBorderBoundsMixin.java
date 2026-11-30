package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-C05: native MovingBorderExtent bounds are {@code getMinX(0.0F)} = {@code center - lerp(0, previousSize, size) / 2},
 * i.e. last tick's size, while getSize() stays current. Only borders that count in ticks (SYS-21) have a previous size.
 */
@Mixin(targets = "net.minecraft.world.level.border.WorldBorder$MovingBorderExtent")
public abstract class MovingBorderBoundsMixin {
    @ModifyExpressionValue(method = {"getMinX", "getMinZ", "getMaxX", "getMaxZ"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/border/WorldBorder$MovingBorderExtent;getSize()D"))
    private double vbp$previousTickSize(double size) {
        WorldBorderTicks.ExtentDuck duck = (WorldBorderTicks.ExtentDuck) this;
        if (duck.vbp$ticksMode() && ParityConfig.on(ParityConfig.NATIVE_BORDER_PREVIOUS_TICK_BOUNDS)) {
            return duck.vbp$previousSize();
        }
        return size;
    }
}
