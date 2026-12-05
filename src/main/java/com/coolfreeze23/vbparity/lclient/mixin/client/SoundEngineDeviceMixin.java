package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.sound.NativeDeviceTracker;
import com.coolfreeze23.vbparity.lclient.LClient;
import com.mojang.blaze3d.audio.Library;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Options;
import net.minecraft.client.sounds.SoundEngine;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 SoundEngine.shouldChangeDevice (switch native_sound_engine): a lost device refreshes the device list at
 * once; otherwise the polled device list is compared with the last one seen, and a switch happens when the current
 * device disappeared (1.21.1 missed this unless the driver reported a disconnect), when the default device differs from
 * the current one (1.21.1 compared old and new default names), or when the selected device came back.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineDeviceMixin {
    @Unique
    private static final Logger VBP$LOGGER = LogUtils.getLogger();

    @Shadow
    @Final
    private Library library;
    @Shadow
    @Final
    private Options options;

    @Inject(method = "shouldChangeDevice", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeDeviceTracking(CallbackInfoReturnable<Boolean> cir) {
        if (!LClient.soundEngine()) {
            return;
        }
        if (this.library.isCurrentDeviceDisconnected()) {
            VBP$LOGGER.info("Audio device was lost!");
            NativeDeviceTracker.forceRefresh();
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(NativeDeviceTracker.shouldChangeDevice(this.library.getCurrentDeviceName(), this.options.soundDevice().get(), VBP$LOGGER));
    }
}
