package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.NativeFramerate;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** CL-13: native inactivity frame-rate limit (FramerateLimitTracker.getFramerateLimit, option default AFK). */
@Mixin(Minecraft.class)
public abstract class MinecraftFramerateMixin {
    @Shadow
    @Final
    private Window window;

    @Inject(method = "getFramerateLimit", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeFramerateLimit(CallbackInfoReturnable<Integer> cir) {
        if (ParityConfig.NATIVE_INACTIVITY_FPS.get()) {
            cir.setReturnValue(NativeFramerate.framerateLimit((Minecraft) (Object) this, this.window.getFramerateLimit()));
        }
    }
}
