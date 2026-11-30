package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.NativeSound;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.audio.Listener;
import java.util.Map;
import net.minecraft.client.Options;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 SoundEngine volume handling:
 * <ul>
 * <li>calculateVolume = clamp(volume, 0, 1) * clamp(category * master, 0, 1) and the OpenAL listener gain stays 1;
 *   1.21.1 clamped volume * category to 1 and applied master as listener gain, so loud sounds (explosions 4.0,
 *   thunder, jukeboxes) ignored the category slider until it went below 1/volume;</li>
 * <li>a category or master slider at 0 silences its sounds instead of stopping them (they come back when raised);</li>
 * <li>sound listeners (the subtitle overlay) hear a sound before the zero-volume check, like native.</li>
 * </ul>
 * Priority 900 so these run before the music-only versions in misc (SoundEngineMusicMixin), which they include.
 */
@Mixin(value = SoundEngine.class, priority = 900)
public abstract class SoundEngineNativeMixin {
    @Shadow private boolean loaded;
    @Shadow @Final private Options options;
    @Shadow @Final private Map<SoundInstance, ChannelAccess.ChannelHandle> instanceToChannel;

    @Shadow
    private float calculateVolume(SoundInstance sound) {
        throw new AssertionError();
    }

    @WrapOperation(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/Mth;clamp(FFF)F"))
    private float vbp$nativeVolume(float value, float min, float max, Operation<Float> original, float volumeMultiplier, SoundSource source) {
        if (!NativeSound.on()) {
            return original.call(value, min, max);
        }
        float master = this.options.getSoundSourceVolume(SoundSource.MASTER);
        float category = source == null || source == SoundSource.MASTER ? 1.0F : this.options.getSoundSourceVolume(source);
        return Mth.clamp(volumeMultiplier, 0.0F, 1.0F) * Mth.clamp(category * master, 0.0F, 1.0F);
    }

    @WrapOperation(method = {"loadLibrary", "updateCategoryVolume"}, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/audio/Listener;setGain(F)V"))
    private void vbp$unitListenerGain(Listener listener, float gain, Operation<Void> original) {
        original.call(listener, NativeSound.on() ? 1.0F : gain);
    }

    @Inject(method = "updateCategoryVolume", at = @At("HEAD"), cancellable = true)
    private void vbp$refreshVolumes(SoundSource category, float volume, CallbackInfo ci) {
        if (!NativeSound.on() || !this.loaded) {
            return;
        }
        // Native refreshCategoryVolume: every sound gets its new volume (master is part of it); nothing is stopped.
        this.instanceToChannel.forEach((sound, handle) -> {
            float newVolume = this.calculateVolume(sound);
            handle.execute(channel -> channel.setVolume(newVolume));
        });
        ci.cancel();
    }

    @WrapOperation(method = "tickNonPaused", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Options;getSoundSourceVolume(Lnet/minecraft/sounds/SoundSource;)F"))
    private float vbp$keepSilentSounds(Options options, SoundSource source, Operation<Float> original) {
        return NativeSound.on() ? 1.0F : original.call(options, source);
    }
}
