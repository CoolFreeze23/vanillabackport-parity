package com.coolfreeze23.vbparity.fmgmt.rules;

import com.coolfreeze23.vbparity.systems.core.GameRuleIds;
import com.coolfreeze23.vbparity.systems.core.mixin.GameRulesTypesAccessor;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's game rule registry as the management protocol sees it: the 59 native ids with their native types
 * and integer bounds ({@code Codec.intRange}), each resolved to the 1.21.1 rule that plays it (renamed rule, inverted
 * rule, or one of the add-on's native rules registered under the native id). A native rule the running game does not
 * have (e.g. the experimental {@code max_minecart_speed}) is known but unavailable, like a feature-disabled native rule.
 */
public final class RpcGameRules {
    /** One native rule. {@code min}/{@code max} only for integer rules. */
    public record Rule(ResourceLocation id, GameRuleType type, int min, int max) {
        public String path() {
            return this.id.getPath();
        }

        public Codec<Object> valueCodec() {
            Codec<?> codec = this.type == GameRuleType.BOOL ? Codec.BOOL : Codec.intRange(this.min, this.max);
            @SuppressWarnings("unchecked")
            Codec<Object> cast = (Codec<Object>) codec;
            return cast;
        }
    }

    /** A native rule bound to the running game's rule. */
    public record Bound(Rule rule, GameRules.Key<?> key, boolean inverted) {
    }

    private static final int MAX = Integer.MAX_VALUE;
    private static final Map<ResourceLocation, Rule> RULES = new LinkedHashMap<>();

    static {
        b("advance_time");
        b("advance_weather");
        b("allow_entering_nether_using_portals");
        b("block_drops");
        b("block_explosion_drop_decay");
        b("command_blocks_work");
        b("command_block_output");
        b("drowning_damage");
        b("elytra_movement_check");
        b("ender_pearls_vanish_on_death");
        b("entity_drops");
        b("fall_damage");
        b("fire_damage");
        i("fire_spread_radius_around_player", -1, MAX);
        b("forgive_dead_players");
        b("freeze_damage");
        b("global_sound_events");
        b("immediate_respawn");
        b("keep_inventory");
        b("lava_source_conversion");
        b("limited_crafting");
        b("locator_bar");
        b("log_admin_commands");
        i("max_block_modifications", 1, MAX);
        i("max_command_forks", 0, MAX);
        i("max_command_sequence_length", 0, MAX);
        i("max_entity_cramming", 0, MAX);
        i("max_minecart_speed", 1, 1000);
        i("max_snow_accumulation_height", 0, 8);
        b("mob_drops");
        b("mob_explosion_drop_decay");
        b("mob_griefing");
        b("natural_health_regeneration");
        b("player_movement_check");
        i("players_nether_portal_creative_delay", 0, MAX);
        i("players_nether_portal_default_delay", 0, MAX);
        i("players_sleeping_percentage", 0, MAX);
        b("projectiles_can_break_blocks");
        b("pvp");
        b("raids");
        i("random_tick_speed", 0, MAX);
        b("reduced_debug_info");
        i("respawn_radius", 0, MAX);
        b("send_command_feedback");
        b("show_advancement_messages");
        b("show_death_messages");
        b("spawner_blocks_work");
        b("spawn_mobs");
        b("spawn_monsters");
        b("spawn_patrols");
        b("spawn_phantoms");
        b("spawn_wandering_traders");
        b("spawn_wardens");
        b("spectators_generate_chunks");
        b("spread_vines");
        b("tnt_explodes");
        b("tnt_explosion_drop_decay");
        b("universal_anger");
        b("water_source_conversion");
    }

    /** Native {@code BuiltInRegistries.GAME_RULE.byNameCodec()}: an id, or the registry's unknown-key error. */
    public static final Codec<Rule> KEY_CODEC = ResourceLocation.CODEC.comapFlatMap(
        id -> {
            Rule rule = RULES.get(id);
            return rule != null ? DataResult.success(rule) : DataResult.error(() -> "Unknown registry key in ResourceKey[minecraft:root / minecraft:game_rule]: " + id);
        },
        Rule::id
    );

    private RpcGameRules() {
    }

    private static void b(String id) {
        ResourceLocation rl = ResourceLocation.withDefaultNamespace(id);
        RULES.put(rl, new Rule(rl, GameRuleType.BOOL, 0, 0));
    }

    private static void i(String id, int min, int max) {
        ResourceLocation rl = ResourceLocation.withDefaultNamespace(id);
        RULES.put(rl, new Rule(rl, GameRuleType.INT, min, max));
    }

    public static Map<ResourceLocation, Rule> all() {
        return Collections.unmodifiableMap(RULES);
    }

    /** The running game's rule for a native rule, or null when the game has none. */
    @Nullable
    public static Bound bind(Rule rule) {
        Map<GameRules.Key<?>, GameRules.Type<?>> types = GameRulesTypesAccessor.vbp$types();
        String nativeId = rule.path();
        GameRules.Key<?> direct = find(types, nativeId);
        if (direct != null) {
            return new Bound(rule, direct, false);
        }
        for (GameRuleIds.Rename rename : GameRuleIds.RENAMES) {
            if (rename.nativeId().equals(nativeId)) {
                GameRules.Key<?> legacy = find(types, rename.legacy());
                if (legacy != null) {
                    return new Bound(rule, legacy, rename.inverted());
                }
            }
        }
        return null;
    }

    /** Every native rule the running game has, in native registry order. */
    public static List<Bound> available() {
        List<Bound> list = new ArrayList<>();
        for (Rule rule : RULES.values()) {
            Bound bound = bind(rule);
            if (bound != null && kindMatches(bound)) {
                list.add(bound);
            }
        }
        return list;
    }

    /** The native rule a 1.21.1 rule plays, with its inversion, or null for a rule the current game does not have. */
    @Nullable
    public static Bound byLegacyKey(GameRules.Key<?> key) {
        for (Bound bound : available()) {
            if (bound.key().getId().equals(key.getId())) {
                return bound;
            }
        }
        return null;
    }

    private static boolean kindMatches(Bound bound) {
        GameRules.Type<?> type = GameRulesTypesAccessor.vbp$types().get(bound.key());
        if (type == null) {
            return false;
        }
        Object value = type.createRule();
        return bound.rule().type() == GameRuleType.BOOL ? value instanceof GameRules.BooleanValue : value instanceof GameRules.IntegerValue;
    }

    @Nullable
    private static GameRules.Key<?> find(Map<GameRules.Key<?>, GameRules.Type<?>> types, String id) {
        for (GameRules.Key<?> key : types.keySet()) {
            if (key.getId().equals(id)) {
                return key;
            }
        }
        return null;
    }

    /** The rule's value in the native sense. */
    public static Object read(GameRules rules, Bound bound) {
        GameRules.Value<?> value = rules.getRule(bound.key());
        if (value instanceof GameRules.BooleanValue bool) {
            return bound.inverted() != bool.get();
        }
        return ((GameRules.IntegerValue) value).get();
    }

    /** Native value of a changed 1.21.1 rule value. */
    public static Object nativeValue(GameRules.Value<?> value, boolean inverted) {
        if (value instanceof GameRules.BooleanValue bool) {
            return inverted != bool.get();
        }
        return ((GameRules.IntegerValue) value).get();
    }

    /** Sets a rule from its native-sense value; fires the rule's change callback (and so the notification). */
    public static void write(GameRules rules, Bound bound, Object nativeValue, net.minecraft.server.MinecraftServer server) {
        GameRules.Value<?> value = rules.getRule(bound.key());
        if (value instanceof GameRules.BooleanValue bool) {
            bool.set(bound.inverted() != (Boolean) nativeValue, server);
        } else {
            ((GameRules.IntegerValue) value).set((Integer) nativeValue, server);
        }
    }
}
