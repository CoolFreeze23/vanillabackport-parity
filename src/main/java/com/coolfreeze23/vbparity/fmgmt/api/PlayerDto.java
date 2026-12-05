package com.coolfreeze23.vbparity.fmgmt.api;

import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerPlayer;

/** Native {@code {id?, name?}} player object. */
public record PlayerDto(Optional<UUID> id, Optional<String> name) {
    public static final MapCodec<PlayerDto> CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(UUIDUtil.STRING_CODEC.optionalFieldOf("id").forGetter(PlayerDto::id), Codec.STRING.optionalFieldOf("name").forGetter(PlayerDto::name))
            .apply(i, PlayerDto::new)
    );

    public static PlayerDto from(GameProfile gameProfile) {
        return new PlayerDto(Optional.of(gameProfile.getId()), Optional.of(gameProfile.getName()));
    }

    public static PlayerDto from(NameAndId nameAndId) {
        return new PlayerDto(Optional.of(nameAndId.id()), Optional.of(nameAndId.name()));
    }

    public static PlayerDto from(ServerPlayer player) {
        return from(player.getGameProfile());
    }
}
