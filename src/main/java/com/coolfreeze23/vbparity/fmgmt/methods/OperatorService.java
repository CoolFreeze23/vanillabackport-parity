package com.coolfreeze23.vbparity.fmgmt.methods;

import com.coolfreeze23.vbparity.fmgmt.NameAndId;
import com.coolfreeze23.vbparity.fmgmt.UserLists;
import com.coolfreeze23.vbparity.fmgmt.api.PlayerDto;
import com.coolfreeze23.vbparity.fmgmt.internalapi.MinecraftApi;
import com.coolfreeze23.vbparity.fmgmt.rules.PermissionLevel;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.server.players.ServerOpListEntry;

public class OperatorService {
    public static List<OperatorDto> get(MinecraftApi minecraftApi) {
        return minecraftApi.operatorListService().getEntries().stream().filter(u -> UserLists.user(u) != null).map(OperatorDto::from).toList();
    }

    public static List<OperatorDto> clear(MinecraftApi minecraftApi, ClientInfo clientInfo) {
        minecraftApi.operatorListService().clear(clientInfo);
        return get(minecraftApi);
    }

    public static List<OperatorDto> remove(MinecraftApi minecraftApi, List<PlayerDto> playerDtos, ClientInfo clientInfo) {
        List<CompletableFuture<Optional<NameAndId>>> fetch = playerDtos.stream()
            .map(playerDto -> minecraftApi.playerListService().getUser(playerDto.id(), playerDto.name()))
            .toList();
        for (Optional<NameAndId> user : Util.sequence(fetch).join()) {
            user.ifPresent(nameAndId -> minecraftApi.operatorListService().deop(nameAndId, clientInfo));
        }
        return get(minecraftApi);
    }

    public static List<OperatorDto> add(MinecraftApi minecraftApi, List<OperatorDto> operators, ClientInfo clientInfo) {
        List<CompletableFuture<Optional<Op>>> fetch = operators.stream()
            .map(
                operator -> minecraftApi.playerListService()
                    .getUser(operator.player().id(), operator.player().name())
                    .thenApply(user -> user.map(nameAndId -> new Op(nameAndId, operator.permissionLevel(), operator.bypassesPlayerLimit())))
            )
            .toList();
        for (Optional<Op> op : Util.sequence(fetch).join()) {
            op.ifPresent(operator -> minecraftApi.operatorListService().op(operator.user(), operator.permissionLevel(), operator.bypassesPlayerLimit(), clientInfo));
        }
        return get(minecraftApi);
    }

    public static List<OperatorDto> set(MinecraftApi minecraftApi, List<OperatorDto> operators, ClientInfo clientInfo) {
        List<CompletableFuture<Optional<Op>>> fetch = operators.stream()
            .map(
                operator -> minecraftApi.playerListService()
                    .getUser(operator.player().id(), operator.player().name())
                    .thenApply(user -> user.map(nameAndId -> new Op(nameAndId, operator.permissionLevel(), operator.bypassesPlayerLimit())))
            )
            .toList();
        Set<Op> finalOperators = Util.sequence(fetch).join().stream().flatMap(Optional::stream).collect(Collectors.toSet());
        Set<Op> currentOperators = minecraftApi.operatorListService()
            .getEntries()
            .stream()
            .filter(entry -> UserLists.user(entry) != null)
            .map(entry -> new Op(new NameAndId(UserLists.user(entry)), Optional.of(PermissionLevel.clamp(entry.getLevel())), Optional.of(entry.getBypassesPlayerLimit())))
            .collect(Collectors.toSet());
        currentOperators.stream()
            .filter(operator -> !finalOperators.contains(operator))
            .forEach(operator -> minecraftApi.operatorListService().deop(operator.user(), clientInfo));
        finalOperators.stream()
            .filter(operator -> !currentOperators.contains(operator))
            .forEach(operator -> minecraftApi.operatorListService().op(operator.user(), operator.permissionLevel(), operator.bypassesPlayerLimit(), clientInfo));
        return get(minecraftApi);
    }

    private record Op(NameAndId user, Optional<Integer> permissionLevel, Optional<Boolean> bypassesPlayerLimit) {
    }

    public record OperatorDto(PlayerDto player, Optional<Integer> permissionLevel, Optional<Boolean> bypassesPlayerLimit) {
        public static final MapCodec<OperatorDto> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                    PlayerDto.CODEC.codec().fieldOf("player").forGetter(OperatorDto::player),
                    PermissionLevel.INT_CODEC.optionalFieldOf("permissionLevel").forGetter(OperatorDto::permissionLevel),
                    Codec.BOOL.optionalFieldOf("bypassesPlayerLimit").forGetter(OperatorDto::bypassesPlayerLimit)
                )
                .apply(i, OperatorDto::new)
        );

        public static OperatorDto from(ServerOpListEntry serverOpListEntry) {
            return new OperatorDto(
                PlayerDto.from(Objects.requireNonNull(UserLists.user(serverOpListEntry))),
                Optional.of(PermissionLevel.clamp(serverOpListEntry.getLevel())),
                Optional.of(serverOpListEntry.getBypassesPlayerLimit())
            );
        }
    }
}
