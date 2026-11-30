package com.coolfreeze23.vbparity.rng.mixin.client;

import com.coolfreeze23.vbparity.garden.client.GardenMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * GARDEN-20 (rest): native MusicManager.tick in a silent spot (the pale garden's empty audio/background_music wins at
 * the camera) is: the fade step, then {@code if (music == null) nextSongDelay = max(nextSongDelay, 100)} and nothing
 * else. A song that is still playing (or fading out) is neither replaced, nor dropped when it ends, nor followed by a new
 * song until the spot stops being silent. VB only skips the rest of the tick once no song is playing, so a song that
 * ended while fading in the pale garden was dropped, drew the next delay and could start a new song that same tick.
 * This runs after VB's HEAD callback (its fade step), right where 1.21.1 reads the situational music.
 */
@Mixin(MusicManager.class)
public abstract class SilentSpotMusicTickMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Nullable private SoundInstance currentMusic;
    @Shadow private int nextSongDelay;

    @Inject(method = "tick", cancellable = true,
        at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/client/Minecraft;getSituationalMusic()Lnet/minecraft/sounds/Music;"))
    private void vbp$silentSpotKeepsTheSong(CallbackInfo ci) {
        // Native MusicManager.tick: no situational music (attribute or pale garden) keeps any current song and only
        // holds the delay at 100 or more, also when nothing is playing (NeoForge would zero the delay).
        if (GardenMusic.isSilent(this.minecraft)) {
            this.nextSongDelay = Math.max(this.nextSongDelay, 100);
            ci.cancel();
        }
    }
}
