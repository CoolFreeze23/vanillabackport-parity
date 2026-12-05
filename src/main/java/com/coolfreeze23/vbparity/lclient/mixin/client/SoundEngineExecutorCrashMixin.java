package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngineExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native 26.2 SoundEngineExecutor.createThread: an uncaught error on the sound thread becomes a crash report
 * (Minecraft.delayCrash) instead of leaving the game silent with nothing reported (switch native_sound_engine, read when
 * the error happens; off: the default handler just prints it).
 */
@Mixin(SoundEngineExecutor.class)
public abstract class SoundEngineExecutorCrashMixin {
    @WrapOperation(method = "createThread", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;start()V"))
    private void vbp$crashHandler(Thread thread, Operation<Void> original) {
        thread.setUncaughtExceptionHandler((t, e) -> {
            if (LClient.soundEngine()) {
                Minecraft.getInstance().delayCrash(CrashReport.forThrowable(e, "Uncaught exception on thread: " + t.getName()));
            } else {
                t.getThreadGroup().uncaughtException(t, e);
            }
        });
        original.call(thread);
    }
}
