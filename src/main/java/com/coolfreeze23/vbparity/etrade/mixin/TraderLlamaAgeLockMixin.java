package com.coolfreeze23.vbparity.etrade.mixin;

import com.coolfreeze23.vbparity.etrade.golden.AgeLock;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native TraderLlama.canDespawn adds {@code !this.isAgeLocked()}. */
@Mixin(TraderLlama.class)
public abstract class TraderLlamaAgeLockMixin {
    @ModifyReturnValue(method = "canDespawn", at = @At("RETURN"))
    private boolean vbp$lockedStays(boolean canDespawn) {
        return canDespawn && !(AgeLock.on() && AgeLock.isAgeLocked((TraderLlama) (Object) this));
    }
}
