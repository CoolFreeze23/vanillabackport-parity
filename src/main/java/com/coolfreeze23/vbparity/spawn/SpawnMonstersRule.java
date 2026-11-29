package com.coolfreeze23.vbparity.spawn;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.spawn.mixin.GameRulesAccessor;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * The native {@code minecraft:spawn_monsters} game rule (26.2 {@code GameRules.SPAWN_MONSTERS}, category spawning,
 * default true). Natively {@code ServerLevel.isSpawningMonsters()} is {@code spawn_mobs && spawn_monsters}; it decides
 * natural monster spawning and the hostile custom spawners (patrols, phantoms, sieges), zombie reinforcements, endermites
 * from ender pearls, piglins from nether portals and creakings from creaking hearts.
 * <p>
 * The rule is registered only if no other mod has registered it (under its 26.2 id {@code spawn_monsters} or the
 * 1.21.9 id {@code spawnMonsters}). Reads go through the key id, so whichever registration exists is used, and a missing
 * or non-boolean rule reads as the native default (true).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class SpawnMonstersRule {
    public static final String ID = "spawn_monsters";
    public static final String LEGACY_ID = "spawnMonsters";
    private static final GameRules.Key<GameRules.BooleanValue> KEY = new GameRules.Key<>(ID, GameRules.Category.SPAWNING);
    private static final GameRules.Key<GameRules.BooleanValue> LEGACY_KEY = new GameRules.Key<>(LEGACY_ID, GameRules.Category.SPAWNING);
    private static volatile boolean registeredByUs;

    private SpawnMonstersRule() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SpawnMonstersRule::registerIfAbsent);
    }

    public static synchronized void registerIfAbsent() {
        boolean enabled;
        try {
            enabled = ParityConfig.NATIVE_GAMERULES.get();
        } catch (IllegalStateException notLoaded) {
            enabled = true;
        }
        if (!enabled) {
            return;
        }
        var types = GameRulesAccessor.vbp$types();
        if (types.containsKey(KEY) || types.containsKey(LEGACY_KEY)) {
            VBParity.LOG.info("Game rule {} already registered by another mod; using it", types.containsKey(KEY) ? ID : LEGACY_ID);
            return;
        }
        GameRules.register(ID, GameRules.Category.SPAWNING, GameRules.BooleanValue.create(true));
        registeredByUs = true;
    }

    /** True while the registered {@code spawn_monsters} rule is this mod's (a later registration by another mod replaces it). */
    public static boolean registeredByUs() {
        return registeredByUs;
    }

    public static void yieldToOtherMod() {
        registeredByUs = false;
    }

    /** Native {@code spawn_monsters} value; true when the switch is off or no such boolean rule exists. */
    public static boolean spawnMonsters(GameRules rules) {
        if (!ParityConfig.NATIVE_GAMERULES.get()) {
            return true;
        }
        Object value = rules.getRule((GameRules.Key) KEY);
        if (value == null) {
            value = rules.getRule((GameRules.Key) LEGACY_KEY);
        }
        return !(value instanceof GameRules.BooleanValue bool) || bool.get();
    }

    public static boolean spawnMonsters(Level level) {
        return spawnMonsters(level.getGameRules());
    }

    /** The rule object of this game, or null; for tests. */
    public static GameRules.BooleanValue rule(GameRules rules) {
        Object value = rules.getRule((GameRules.Key) KEY);
        if (value == null) {
            value = rules.getRule((GameRules.Key) LEGACY_KEY);
        }
        return value instanceof GameRules.BooleanValue bool ? bool : null;
    }
}
