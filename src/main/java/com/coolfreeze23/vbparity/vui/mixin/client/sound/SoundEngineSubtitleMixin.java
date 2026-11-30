package com.coolfreeze23.vbparity.vui.mixin.client.sound;

import com.coolfreeze23.vbparity.vui.sound.NativeSound;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native SoundEngine.play tells its listeners (the subtitle overlay) about a sound before the zero-volume check, so a
 * sound of a muted category still shows its subtitle. 1.21.1 only notifies them for sounds it plays; here the skipped
 * ones are announced too, with the same range argument.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineSubtitleMixin {
    @Shadow @Final private List<SoundEventListener> listeners;

    @Inject(method = "play", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lorg/slf4j/Logger;debug(Lorg/slf4j/Marker;Ljava/lang/String;Ljava/lang/Object;)V"))
    private void vbp$announceSilent(SoundInstance sound, CallbackInfo ci, @Local WeighedSoundEvents events) {
        if (!NativeSound.on() || this.listeners.isEmpty()) {
            return;
        }
        Sound resolved = sound.getSound();
        float range = !sound.isRelative() && sound.getAttenuation() != SoundInstance.Attenuation.NONE
            ? Math.max(sound.getVolume(), 1.0F) * resolved.getAttenuationDistance()
            : Float.POSITIVE_INFINITY;
        for (SoundEventListener listener : this.listeners) {
            listener.onPlaySound(sound, events, range);
        }
    }
}
