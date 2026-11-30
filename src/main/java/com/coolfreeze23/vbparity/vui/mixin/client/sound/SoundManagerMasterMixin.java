package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.NativeSound;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native SoundManager.updateSourceVolume: a master slider at 0 silences every sound instead of stopping them all. */
@Mixin(SoundManager.class)
public abstract class SoundManagerMasterMixin {
    @WrapOperation(method = "updateSourceVolume", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"))
    private void vbp$noStopAtZeroMaster(SoundManager self, Operation<Void> original) {
        if (!NativeSound.on()) {
            original.call(self);
        }
    }
}
