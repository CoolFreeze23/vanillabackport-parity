package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * FIN-SERVER-11. Native FlintAndSteelDispenseItemBehavior has no final "nothing to light" failure: the dispense stays a
 * success (durability loss, success click). Ordinal 1 is that final {@code setSuccess(false)}; ordinal 0 is the leading
 * {@code setSuccess(true)}.
 */
@Mixin(targets = "net.minecraft.core.dispenser.DispenseItemBehavior$8")
public abstract class FlintDispenseSuccessMixin extends OptionalDispenseItemBehavior {
    @ModifyArg(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "setSuccess(Z)V", ordinal = 1)
    )
    private boolean vbp$nativeNoFail(boolean success) {
        return ParityConfig.on(ParityConfig.NATIVE_FLINT_DISPENSE) || success;
    }
}
