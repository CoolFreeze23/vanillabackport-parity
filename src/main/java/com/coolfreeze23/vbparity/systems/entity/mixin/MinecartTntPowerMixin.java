package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.NativeTntPower;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-32: native MinecartTNT {@code explosion_power} (base, default 4) and {@code explosion_speed_factor} (default 1),
 * both clamped 0 to 128: power = base + factor * random * 1.5 * min(speed, 5), in the native multiplication order.
 */
@Mixin(MinecartTNT.class)
public abstract class MinecartTntPowerMixin implements NativeTntPower {
    @Unique
    private float vbp$explosionPowerBase = 4.0F;
    @Unique
    private float vbp$explosionSpeedFactor = 1.0F;

    @Override
    public float vbp$explosionPower() {
        return this.vbp$explosionPowerBase;
    }

    @Override
    public float vbp$explosionSpeedFactor() {
        return this.vbp$explosionSpeedFactor;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readPower(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_NBT_KEYS.get()) {
            this.vbp$explosionPowerBase = tag.contains("explosion_power", Tag.TAG_ANY_NUMERIC) ? Mth.clamp(tag.getFloat("explosion_power"), 0.0F, 128.0F) : 4.0F;
            this.vbp$explosionSpeedFactor = tag.contains("explosion_speed_factor", Tag.TAG_ANY_NUMERIC)
                ? Mth.clamp(tag.getFloat("explosion_speed_factor"), 0.0F, 128.0F) : 1.0F;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$savePower(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_NBT_KEYS.get()) {
            if (this.vbp$explosionPowerBase != 4.0F) {
                tag.putFloat("explosion_power", this.vbp$explosionPowerBase);
            }
            if (this.vbp$explosionSpeedFactor != 1.0F) {
                tag.putFloat("explosion_speed_factor", this.vbp$explosionSpeedFactor);
            }
        }
    }

    @ModifyConstant(method = "explode(Lnet/minecraft/world/damagesource/DamageSource;D)V", constant = @Constant(doubleValue = 4.0))
    private double vbp$base(double original) {
        return ParityConfig.NATIVE_NBT_KEYS.get() ? this.vbp$explosionPowerBase : original;
    }

    @ModifyExpressionValue(method = "explode(Lnet/minecraft/world/damagesource/DamageSource;D)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextDouble()D"))
    private double vbp$factor(double random) {
        return ParityConfig.NATIVE_NBT_KEYS.get() ? this.vbp$explosionSpeedFactor * random : random;
    }
}
