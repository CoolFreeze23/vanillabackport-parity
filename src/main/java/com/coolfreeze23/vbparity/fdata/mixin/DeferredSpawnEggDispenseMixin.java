package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.behavior.NativeSpawnEggDispense;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-12. Mod spawn eggs (VanillaBackport's) get the native spawn egg dispense behaviour. */
@Mixin(DeferredSpawnEggItem.class)
public abstract class DeferredSpawnEggDispenseMixin {
    @ModifyReturnValue(method = "createDispenseBehavior", at = @At("RETURN"))
    private DispenseItemBehavior vbp$nativeDispense(DispenseItemBehavior behavior) {
        return behavior == null || behavior instanceof NativeSpawnEggDispense ? behavior : new NativeSpawnEggDispense(behavior);
    }
}
