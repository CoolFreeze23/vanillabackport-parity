package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.ExtraCodecs;

/** Native 26.2 {@code BackgroundMusic} (value of {@code minecraft:audio/background_music}). */
public record BackgroundMusic(Optional<Music> defaultMusic, Optional<Music> creativeMusic, Optional<Music> underwaterMusic) {
    public static final BackgroundMusic EMPTY = new BackgroundMusic(Optional.empty(), Optional.empty(), Optional.empty());
    public static final BackgroundMusic OVERWORLD = new BackgroundMusic(Optional.of(Musics.GAME), Optional.of(Musics.CREATIVE), Optional.empty());
    /** Native Music.CODEC: delays non-negative, replace_current_music optional (1.21.1 requires it). */
    public static final Codec<Music> MUSIC_CODEC = RecordCodecBuilder.create(i -> i.group(
            SoundEvent.CODEC.fieldOf("sound").forGetter(Music::getEvent),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("min_delay").forGetter(Music::getMinDelay),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("max_delay").forGetter(Music::getMaxDelay),
            Codec.BOOL.optionalFieldOf("replace_current_music", false).forGetter(Music::replaceCurrentMusic)
    ).apply(i, Music::new));
    public static final Codec<BackgroundMusic> CODEC = RecordCodecBuilder.create(i -> i.group(
            MUSIC_CODEC.optionalFieldOf("default").forGetter(BackgroundMusic::defaultMusic),
            MUSIC_CODEC.optionalFieldOf("creative").forGetter(BackgroundMusic::creativeMusic),
            MUSIC_CODEC.optionalFieldOf("underwater").forGetter(BackgroundMusic::underwaterMusic)
    ).apply(i, BackgroundMusic::new));

    public BackgroundMusic(Music music) {
        this(Optional.of(music), Optional.empty(), Optional.empty());
    }

    public BackgroundMusic withUnderwater(Music underwaterMusic) {
        return new BackgroundMusic(this.defaultMusic, this.creativeMusic, Optional.of(underwaterMusic));
    }

    public Optional<Music> select(boolean isCreative, boolean isUnderwater) {
        if (isUnderwater && this.underwaterMusic.isPresent()) {
            return this.underwaterMusic;
        }
        return isCreative && this.creativeMusic.isPresent() ? this.creativeMusic : this.defaultMusic;
    }
}
