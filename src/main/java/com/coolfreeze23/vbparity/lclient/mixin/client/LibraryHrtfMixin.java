package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Library;
import java.nio.IntBuffer;
import org.lwjgl.openal.ALC10;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 Library.createAttributes (switch native_sound_engine): the HRTF choice (ALC_HRTF_SOFT on/off, HRTF id 0)
 * is passed with the output limiter in the attribute list the context is created with, instead of 1.21.1's separate
 * alcResetDeviceSOFT before a context exists. "Directional Audio: OFF" then really turns OpenAL Soft's HRTF off.
 */
@Mixin(Library.class)
public abstract class LibraryHrtfMixin {
    @Shadow
    private long currentDevice;

    @Unique
    private boolean vbp$hrtf;

    @Inject(method = "setHrtf", at = @At("HEAD"), cancellable = true)
    private void vbp$deferHrtf(boolean enableHrtf, CallbackInfo ci) {
        if (LClient.soundEngine()) {
            this.vbp$hrtf = enableHrtf;
            ci.cancel();
        }
    }

    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Lorg/lwjgl/openal/ALC10;alcCreateContext(JLjava/nio/IntBuffer;)J"))
    private long vbp$nativeAttributes(long device, IntBuffer attributes, Operation<Long> original) {
        if (!LClient.soundEngine()) {
            return original.call(device, attributes);
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer attr = stack.callocInt(11);
            if (ALC10.alcGetInteger(this.currentDevice, 6548) > 0) {
                attr.put(6546).put(this.vbp$hrtf ? 1 : 0);
                attr.put(6550).put(0);
            }
            attr.put(6554).put(1);
            attr.put(0).flip();
            return original.call(device, attr);
        }
    }
}
