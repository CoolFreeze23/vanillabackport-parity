package com.coolfreeze23.vbparity.sweep.env;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.biome.AmbientAdditionsSettings;
import net.minecraft.world.level.biome.AmbientMoodSettings;

/**
 * Native 26.2 {@code AmbientSounds} (value of {@code minecraft:audio/ambient_sounds}). The 1.21.1 mood and additions
 * settings records have the same fields and codecs as native's, so they are used as they are.
 */
public record AmbientSounds(Optional<Holder<SoundEvent>> loop, Optional<AmbientMoodSettings> mood, List<AmbientAdditionsSettings> additions) {
    public static final AmbientSounds EMPTY = new AmbientSounds(Optional.empty(), Optional.empty(), List.of());
    public static final AmbientSounds LEGACY_CAVE_SETTINGS = new AmbientSounds(Optional.empty(), Optional.of(AmbientMoodSettings.LEGACY_CAVE_SETTINGS), List.of());
    public static final Codec<AmbientSounds> CODEC = RecordCodecBuilder.create(i -> i.group(
            SoundEvent.CODEC.optionalFieldOf("loop").forGetter(AmbientSounds::loop),
            AmbientMoodSettings.CODEC.optionalFieldOf("mood").forGetter(AmbientSounds::mood),
            compactList(AmbientAdditionsSettings.CODEC).optionalFieldOf("additions", List.of()).forGetter(AmbientSounds::additions)
    ).apply(i, AmbientSounds::new));

    /** Native ExtraCodecs.compactListCodec: a single element or a list. */
    static <E> Codec<List<E>> compactList(Codec<E> element) {
        Codec<List<E>> list = element.listOf();
        return Codec.either(list, element).xmap(
                either -> either.map(l -> l, List::of),
                l -> l.size() == 1 ? com.mojang.datafixers.util.Either.right(l.getFirst()) : com.mojang.datafixers.util.Either.left(l))
                .validate(DataResult::success);
    }
}
