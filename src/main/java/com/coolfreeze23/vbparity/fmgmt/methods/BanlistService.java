package com.coolfreeze23.vbparity.fmgmt.methods;

import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.UserLists;
import com.coolfreeze23.vbparity.fmgmt.api.PlayerDto;
import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.util.ExtraCodecs;
import org.jetbrains.annotations.Nullable;

public class BanlistService {
    private static final String BAN_SOURCE = "Management server";

    public static List<UserBanDto> get(MinecraftApi minecraftApi) {
        return minecraftApi.banListService()
            .getUserBanEntries()
            .stream()
            .filter(p -> UserLists.user(p) != null)
            .map(UserBan::from)
            .map(UserBanDto::from)
            .toList();
    }

    public static List<UserBanDto> add(MinecraftApi minecraftApi, List<UserBanDto> bans, ClientInfo clientInfo) {
        List<CompletableFuture<Optional<UserBan>>> fetch = bans.stream()
            .map(ban -> minecraftApi.playerListService().getUser(ban.player().id(), ban.player().name()).thenApply(u -> u.map(ban::toUserBan)))
            .toList();
        for (Optional<UserBan> ban : Util.sequence(fetch).join()) {
            if (!ban.isEmpty()) {
                UserBan userBan = ban.get();
                minecraftApi.banListService().addUserBan(userBan.toBanEntry(), clientInfo);
                ServerPlayer player = minecraftApi.playerListService().getPlayer(ban.get().player().id());
                if (player != null) {
                    player.connection.disconnect(Component.translatable("multiplayer.disconnect.banned"));
                }
            }
        }
        return get(minecraftApi);
    }

    public static List<UserBanDto> clear(MinecraftApi minecraftApi, ClientInfo clientInfo) {
        minecraftApi.banListService().clearUserBans(clientInfo);
        return get(minecraftApi);
    }

    public static List<UserBanDto> remove(MinecraftApi minecraftApi, List<PlayerDto> remove, ClientInfo clientInfo) {
        List<CompletableFuture<Optional<NameAndId>>> fetch = remove.stream()
            .map(playerDto -> minecraftApi.playerListService().getUser(playerDto.id(), playerDto.name()))
            .toList();
        for (Optional<NameAndId> user : Util.sequence(fetch).join()) {
            if (!user.isEmpty()) {
                minecraftApi.banListService().removeUserBan(user.get(), clientInfo);
            }
        }
        return get(minecraftApi);
    }

    public static List<UserBanDto> set(MinecraftApi minecraftApi, List<UserBanDto> bans, ClientInfo clientInfo) {
        List<CompletableFuture<Optional<UserBan>>> fetch = bans.stream()
            .map(ban -> minecraftApi.playerListService().getUser(ban.player().id(), ban.player().name()).thenApply(u -> u.map(ban::toUserBan)))
            .toList();
        Set<UserBan> finalBans = Util.sequence(fetch).join().stream().flatMap(Optional::stream).collect(Collectors.toSet());
        Set<UserBan> currentBans = minecraftApi.banListService()
            .getUserBanEntries()
            .stream()
            .filter(entry -> UserLists.user(entry) != null)
            .map(UserBan::from)
            .collect(Collectors.toSet());
        currentBans.stream().filter(ban -> !finalBans.contains(ban)).forEach(ban -> minecraftApi.banListService().removeUserBan(ban.player(), clientInfo));
        finalBans.stream().filter(ban -> !currentBans.contains(ban)).forEach(ban -> {
            minecraftApi.banListService().addUserBan(ban.toBanEntry(), clientInfo);
            ServerPlayer player = minecraftApi.playerListService().getPlayer(ban.player().id());
            if (player != null) {
                player.connection.disconnect(Component.translatable("multiplayer.disconnect.banned"));
            }
        });
        return get(minecraftApi);
    }

    private record UserBan(NameAndId player, @Nullable String reason, String source, Optional<Instant> expires) {
        private static UserBan from(UserBanListEntry entry) {
            return new UserBan(
                new NameAndId(Objects.requireNonNull(UserLists.user(entry))), entry.getReason(), entry.getSource(),
                Optional.ofNullable(entry.getExpires()).map(Date::toInstant)
            );
        }

        private UserBanListEntry toBanEntry() {
            return new UserBanListEntry(this.player().toProfile(), null, this.source(), this.expires().map(Date::from).orElse(null), this.reason());
        }
    }

    public record UserBanDto(PlayerDto player, Optional<String> reason, Optional<String> source, Optional<Instant> expires) {
        public static final MapCodec<UserBanDto> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    PlayerDto.CODEC.codec().fieldOf("player").forGetter(UserBanDto::player),
                    Codec.STRING.optionalFieldOf("reason").forGetter(UserBanDto::reason),
                    Codec.STRING.optionalFieldOf("source").forGetter(UserBanDto::source),
                    ExtraCodecs.INSTANT_ISO8601.optionalFieldOf("expires").forGetter(UserBanDto::expires)
                )
                .apply(i, UserBanDto::new)
        );

        private static UserBanDto from(UserBan ban) {
            return new UserBanDto(PlayerDto.from(ban.player()), Optional.ofNullable(ban.reason()), Optional.of(ban.source()), ban.expires());
        }

        public static UserBanDto from(UserBanListEntry entry) {
            return from(UserBan.from(entry));
        }

        private UserBan toUserBan(NameAndId nameAndId) {
            return new UserBan(nameAndId, this.reason().orElse(null), this.source().orElse(BAN_SOURCE), this.expires());
        }
    }
}
