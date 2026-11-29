package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hopper audit (tech-outputs.md:7): the hopper and hopper minecart logic of 1.21.1 and 26.2 is the same step for step
 * (eject, suck, cooldown 8 / 7, item pickup box, entity containers). The one data difference: native loads a missing
 * TransferCooldown as -1 (NO_COOLDOWN_TIME, input.getIntOr), 1.21.1 as 0. Switch native_hopper_defaults.
 */
@Mixin(HopperBlockEntity.class)
public abstract class HopperCooldownDefaultMixin {
    @Shadow
    private int cooldownTime;

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void vbp$nativeMissingCooldown(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (!tag.contains("TransferCooldown") && ParityConfig.NATIVE_HOPPER_DEFAULTS.get()) {
            this.cooldownTime = -1;
        }
    }
}
