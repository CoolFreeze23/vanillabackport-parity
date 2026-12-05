package com.coolfreeze23.vbparity.fmgmt.methods;

import com.coolfreeze23.vbparity.fmgmt.api.PlayerDto;
import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

public class PlayerService {
    private static final Component DEFAULT_KICK_MESSAGE = Component.translatable("multiplayer.disconnect.kicked");

    public static List<PlayerDto> get(MinecraftApi minecraftApi) {
        return minecraftApi.playerListService().getPlayers().stream().map(PlayerDto::from).toList();
    }

    public static List<PlayerDto> kick(MinecraftApi minecraftApi, List<KickDto> kick, ClientInfo clientInfo) {
        List<PlayerDto> kicked = new ArrayList<>();
        for (KickDto kickDto : kick) {
            ServerPlayer serverPlayer = getServerPlayer(minecraftApi, kickDto.player());
            if (serverPlayer != null) {
                minecraftApi.playerListService().remove(serverPlayer, clientInfo);
                serverPlayer.connection.disconnect(kickDto.message.flatMap(Message::asComponent).orElse(DEFAULT_KICK_MESSAGE));
                kicked.add(kickDto.player());
            }
        }
        return kicked;
    }

    @Nullable
    private static ServerPlayer getServerPlayer(MinecraftApi minecraftApi, PlayerDto playerDto) {
        if (playerDto.id().isPresent()) {
            return minecraftApi.playerListService().getPlayer(playerDto.id().get());
        } else {
            return playerDto.name().isPresent() ? minecraftApi.playerListService().getPlayerByName(playerDto.name().get()) : null;
        }
    }

    public record KickDto(PlayerDto player, Optional<Message> message) {
        public static final MapCodec<KickDto> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    PlayerDto.CODEC.codec().fieldOf("player").forGetter(KickDto::player),
                    Message.CODEC.optionalFieldOf("message").forGetter(KickDto::message)
                )
                .apply(i, KickDto::new)
        );
    }
}
