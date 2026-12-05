package com.coolfreeze23.vbparity.lclient.sound;

import com.blackgear.vanillabackport.client.api.modules.music_on_pause.MusicTickAccess;
import com.blackgear.vanillabackport.core.mixin.client.access.SoundEngineAccessor;
import com.blackgear.vanillabackport.core.mixin.client.access.SoundManagerAccessor;
import com.coolfreeze23.vbparity.vui.sound.UiSounds;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundSource;

/**
 * Native Minecraft.runTick: whenever the game becomes paused, {@code soundManager.pauseAllExcept(MUSIC, UI)}. 1.21.1
 * only paused sounds in pauseGame (Escape, focus loss), so opening any other pausing screen (advancements, statistics,
 * a book...) left world sounds playing. VB's pause keeps MUSIC; MASTER and UI interface sounds are let on like the
 * add-on's pauseGame hook does (1.21.1 interface sounds use MASTER).
 */
public final class NativeSoundPause {
    private NativeSoundPause() {
    }

    public static void onPaused(Minecraft minecraft) {
        SoundManager manager = minecraft.getSoundManager();
        SoundEngineAccessor engine = (SoundEngineAccessor) ((SoundManagerAccessor) manager).getSoundEngine();
        if (!engine.isLoaded()) {
            return;
        }
        ((MusicTickAccess) manager).pauseAllExcept(SoundSource.MUSIC);
        for (Map.Entry<SoundInstance, ChannelAccess.ChannelHandle> entry : engine.getInstanceToChannel().entrySet()) {
            SoundInstance sound = entry.getKey();
            if (sound.getSource() == SoundSource.MASTER || sound.getSource() == UiSounds.UI) {
                float volume = engine.callCalculateVolume(sound);
                entry.getValue().execute(channel -> {
                    channel.setVolume(volume);
                    channel.unpause();
                });
            }
        }
    }
}
