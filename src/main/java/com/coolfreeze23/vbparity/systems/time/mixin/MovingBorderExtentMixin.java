package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-21: native WorldBorder.MovingBorderExtent. A border that starts moving while its world counts border time in ticks
 * keeps a remaining-tick counter that {@code update()} (one call per {@code WorldBorder.tick()}) decreases, and its size is
 * {@code lerp((duration - remaining) / duration, from, to)}. Borders started in millisecond mode keep the 1.21.1 clock.
 */
@Mixin(targets = "net.minecraft.world.level.border.WorldBorder$MovingBorderExtent")
public abstract class MovingBorderExtentMixin implements WorldBorderTicks.ExtentDuck {
    @Shadow
    @Final
    private double from;
    @Shadow
    @Final
    private double to;
    @Shadow
    @Final
    private double lerpDuration;

    @Unique
    private boolean vbp$ticks;
    @Unique
    private long vbp$remaining;

    @Override
    public boolean vbp$ticksMode() {
        return this.vbp$ticks;
    }

    @Override
    public double vbp$previousSize() {
        long previous = Math.min(this.vbp$remaining + 1, (long) this.lerpDuration);
        double progress = (this.lerpDuration - previous) / this.lerpDuration;
        return progress < 1.0 ? Mth.lerp(progress, this.from, this.to) : this.to;
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$init(WorldBorder border, double from, double to, long duration, CallbackInfo ci) {
        this.vbp$ticks = WorldBorderTicks.ticksMode(border);
        this.vbp$remaining = duration;
    }

    @Inject(method = "getSize", at = @At("HEAD"), cancellable = true)
    private void vbp$tickSize(CallbackInfoReturnable<Double> cir) {
        if (this.vbp$ticks) {
            double progress = (this.lerpDuration - this.vbp$remaining) / this.lerpDuration;
            cir.setReturnValue(progress < 1.0 ? Mth.lerp(progress, this.from, this.to) : this.to);
        }
    }

    @Inject(method = "getLerpRemainingTime", at = @At("HEAD"), cancellable = true)
    private void vbp$tickRemaining(CallbackInfoReturnable<Long> cir) {
        if (this.vbp$ticks) {
            cir.setReturnValue(this.vbp$remaining);
        }
    }

    @Inject(method = "update", at = @At("HEAD"))
    private void vbp$tickUpdate(CallbackInfoReturnable<?> cir) {
        if (this.vbp$ticks) {
            this.vbp$remaining--;
        }
    }
}
