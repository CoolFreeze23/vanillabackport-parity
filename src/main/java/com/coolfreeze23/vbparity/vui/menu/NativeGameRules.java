package com.coolfreeze23.vbparity.vui.menu;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.GameRuleIds;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Dynamic;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.slf4j.Logger;

/**
 * Native 26.2 in-world game rule editing (switch native_world_options): ServerboundClientCommandPacket
 * REQUEST_GAMERULE_VALUES, ClientboundGameRuleValuesPacket and ServerboundSetGameRulePacket, as optional payloads
 * ({@code vbparity:request_game_rules}, {@code vbparity:game_rule_values}, {@code vbparity:set_game_rules}) so vanilla
 * clients and servers still connect. Rules travel by their 1.21.1 key and serialized value (the save format), which is
 * what both ends' GameRules use. The server handlers are native ServerGamePacketListenerImpl.sendGameRuleValues and
 * handleSetGameRule: game-master permission (level 2) required, unknown rules and unparsable values ignored, each change
 * set with its change listener and announced to every operator as "commands.gamerule.set" with the rule's current id.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class NativeGameRules {
    private static final Logger LOGGER = LogUtils.getLogger();

    private NativeGameRules() {
    }

    public static boolean on() {
        return Switch.on(ParityConfig.NATIVE_WORLD_OPTIONS);
    }

    public record Request() implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "request_game_rules"));
        public static final StreamCodec<FriendlyByteBuf, Request> STREAM_CODEC = StreamCodec.unit(new Request());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Values(Map<String, String> values) implements CustomPacketPayload {
        public static final Type<Values> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "game_rule_values"));
        public static final StreamCodec<FriendlyByteBuf, Values> STREAM_CODEC = ByteBufCodecs.<FriendlyByteBuf, String, String, Map<String, String>>map(
                HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8)
            .map(Values::new, Values::values);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Entry(String rule, String value) {
        public static final StreamCodec<FriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Entry::rule,
            ByteBufCodecs.STRING_UTF8, Entry::value,
            Entry::new);
    }

    public record SetRules(List<Entry> entries) implements CustomPacketPayload {
        public static final Type<SetRules> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("vbparity", "set_game_rules"));
        public static final StreamCodec<FriendlyByteBuf, SetRules> STREAM_CODEC = StreamCodec.composite(
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), SetRules::entries,
            SetRules::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Client receiver, installed by the client class. */
    public static volatile java.util.function.Consumer<Values> clientHandler = p -> {
    };

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1").optional();
        registrar.playToServer(Request.TYPE, Request.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    sendValues(player);
                }
            }));
        registrar.playToServer(SetRules.TYPE, SetRules.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> {
                if (context.player() instanceof ServerPlayer player) {
                    handleSet(player, payload);
                }
            }));
        registrar.playToClient(Values.TYPE, Values.STREAM_CODEC,
            (payload, context) -> context.enqueueWork(() -> clientHandler.accept(payload)));
    }

    /** Native's COMMANDS_GAMEMASTER permission. */
    static boolean isGameMaster(ServerPlayer player) {
        return player.hasPermissions(2);
    }

    /** Native sendGameRuleValues; returns the values sent (null when refused). */
    public static Map<String, String> sendValues(ServerPlayer player) {
        if (!on()) {
            return null;
        }
        if (!isGameMaster(player)) {
            LOGGER.warn("Player {} tried to request game rule values without required permissions", player.getGameProfile().getName());
            return null;
        }
        Map<String, String> values = values(player.serverLevel().getGameRules());
        if (player.connection != null && player.connection.hasChannel(Values.TYPE)) {
            PacketDistributor.sendToPlayer(player, new Values(values));
        }
        return values;
    }

    /** Every rule's key and serialized value. */
    public static Map<String, String> values(GameRules rules) {
        Map<String, String> values = new LinkedHashMap<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                values.put(key.getId(), rules.getRule(key).serialize());
            }
        });
        return values;
    }

    /** Native handleSetGameRule. Returns the number of rules changed (for tests). */
    public static int handleSet(ServerPlayer player, SetRules packet) {
        if (!on()) {
            return 0;
        }
        if (!isGameMaster(player)) {
            LOGGER.warn("Player {} tried to set game rule values without required permissions", player.getGameProfile().getName());
            return 0;
        }
        MinecraftServer server = player.server;
        GameRules rules = player.serverLevel().getGameRules();
        Map<String, GameRules.Key<?>> keys = keys();
        int changed = 0;
        for (Entry entry : packet.entries()) {
            GameRules.Key<?> key = keys.get(entry.rule());
            if (key == null) {
                LOGGER.warn("Received request to set unknown game rule: {}", entry.rule());
            } else if (set(server, rules, key, entry.value())) {
                changed++;
            }
        }
        return changed;
    }

    public static Map<String, GameRules.Key<?>> keys() {
        Map<String, GameRules.Key<?>> keys = new HashMap<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
                keys.put(key.getId(), key);
            }
        });
        return keys;
    }

    /** Native setGameRuleValue: deserialize (only valid values), set with the change listener, tell the operators. */
    private static <T extends GameRules.Value<T>> boolean set(MinecraftServer server, GameRules rules, GameRules.Key<T> key, String value) {
        T current = rules.getRule(key);
        if (!valid(key, current, value)) {
            return false;
        }
        CompoundTag tag = new CompoundTag();
        tag.putString(key.getId(), value);
        T parsed = new GameRules(new Dynamic<>(NbtOps.INSTANCE, tag)).getRule(key);
        current.setFrom(parsed, server);
        String shown = shownId(key.getId());
        String shownValue = current.toString();
        GameRuleIds.Rename rename = GameRuleIds.byLegacy(key.getId());
        if (rename != null && rename.inverted() && current instanceof GameRules.BooleanValue bool) {
            shownValue = Boolean.toString(!bool.get());
        }
        Component message = Component.translatable("commands.gamerule.set", shown, shownValue);
        PlayerList players = server.getPlayerList();
        for (ServerPlayer op : new ArrayList<>(players.getPlayers())) {
            if (players.isOp(op.getGameProfile())) {
                op.sendSystemMessage(message);
            }
        }
        return true;
    }

    /** Native BooleanRule/IntegerRule deserialize accept only a boolean / an int within the rule's bounds. */
    private static <T extends GameRules.Value<T>> boolean valid(GameRules.Key<T> key, T current, String value) {
        if (current instanceof GameRules.BooleanValue) {
            return value.equals("true") || value.equals("false");
        }
        if (current instanceof GameRules.IntegerValue) {
            int parsed;
            try {
                parsed = Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return false;
            }
            GameRuleIds.Rename rename = GameRuleIds.byLegacy(key.getId());
            return rename == null || !rename.hasBounds() || parsed >= rename.min() && parsed <= rename.max();
        }
        return true;
    }

    /** The id native shows for a rule (its renamed id, else the 1.21.1 one). */
    public static String shownId(String legacy) {
        GameRuleIds.Rename rename = GameRuleIds.byLegacy(legacy);
        return rename != null ? rename.nativeId() : legacy;
    }
}
