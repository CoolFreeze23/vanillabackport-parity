package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.NativeTntPower;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-32: native PrimedTnt {@code explosion_power} (default 4, clamped 0 to 128, saved only when not 4). */
@Mixin(PrimedTnt.class)
public abstract class PrimedTntPowerMixin implements NativeTntPower {
    @Unique
    private float vbp$explosionPower = 4.0F;

    @Override
    public float vbp$explosionPower() {
        return this.vbp$explosionPower;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$readPower(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_NBT_KEYS.get()) {
            this.vbp$explosionPower = tag.contains("explosion_power", Tag.TAG_ANY_NUMERIC) ? Mth.clamp(tag.getFloat("explosion_power"), 0.0F, 128.0F) : 4.0F;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$savePower(CompoundTag tag, CallbackInfo ci) {
        if (ParityConfig.NATIVE_NBT_KEYS.get() && this.vbp$explosionPower != 4.0F) {
            tag.putFloat("explosion_power", this.vbp$explosionPower);
        }
    }

    @ModifyConstant(method = "explode", constant = @Constant(floatValue = 4.0F))
    private float vbp$power(float original) {
        return ParityConfig.NATIVE_NBT_KEYS.get() ? this.vbp$explosionPower : original;
    }
}
