package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.mixin.GameRuleTypeAccessor;
import com.coolfreeze23.vbparity.systems.core.mixin.GameRulesTypesAccessor;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's game rules that 1.21.1 lacks (SYS-04, SYS-07..11): {@code pvp}, {@code allow_entering_nether_using_portals},
 * {@code command_blocks_work}, {@code spawner_blocks_work}, {@code player_movement_check} and
 * {@code fire_spread_radius_around_player}, with native ids, categories, defaults and bounds.
 * <p>
 * Each rule is registered at common setup only if its switch is on and no other mod registered the same id; reads go
 * through the id, so whichever registration exists is used. A later registration of the same id by another mod replaces
 * ours instead of crashing ({@code GameRulesNativeRegisterMixin}). A missing rule reads as the native default.
 * <p>
 * Also installs the current game's integer bounds on the 1.21.1 integer rules (SYS-17).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeRules {
    public static final String PVP = "pvp";
    public static final String ALLOW_ENTERING_NETHER = "allow_entering_nether_using_portals";
    public static final String COMMAND_BLOCKS_WORK = "command_blocks_work";
    public static final String SPAWNER_BLOCKS_WORK = "spawner_blocks_work";
    public static final String PLAYER_MOVEMENT_CHECK = "player_movement_check";
    public static final String FIRE_SPREAD_RADIUS = "fire_spread_radius_around_player";

    private static final Set<String> REGISTERED_BY_US = ConcurrentHashMap.newKeySet();
    /** Native [min, max] of an integer rule, by its rule type (one type object per rule). */
    private static final Map<GameRules.Type<?>, int[]> BOUNDS = new ConcurrentHashMap<>();
    private static volatile boolean boundsInstalled;

    private NativeRules() {
    }

    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(NativeRules::registerAll);
    }

    private static boolean on(Supplier<Boolean> sw) {
        try {
            return sw.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static synchronized void registerAll() {
        if (on(ParityConfig.NATIVE_PVP_GAMERULE::get)) {
            registerBoolean(PVP, GameRules.Category.PLAYER, true);
        }
        if (on(ParityConfig.NATIVE_NETHER_PORTAL_GAMERULE::get)) {
            registerBoolean(ALLOW_ENTERING_NETHER, GameRules.Category.MISC, true);
        }
        if (on(ParityConfig.NATIVE_COMMAND_BLOCKS_GAMERULE::get)) {
            registerBoolean(COMMAND_BLOCKS_WORK, GameRules.Category.MISC, true);
        }
        if (on(ParityConfig.NATIVE_SPAWNER_BLOCKS_GAMERULE::get)) {
            registerBoolean(SPAWNER_BLOCKS_WORK, GameRules.Category.MISC, true);
        }
        if (on(ParityConfig.NATIVE_PLAYER_MOVEMENT_GAMERULE::get)) {
            registerBoolean(PLAYER_MOVEMENT_CHECK, GameRules.Category.PLAYER, true);
        }
        if (on(ParityConfig.NATIVE_FIRE_SPREAD_RADIUS::get)) {
            registerInteger(FIRE_SPREAD_RADIUS, GameRules.Category.UPDATES, 128, -1, Integer.MAX_VALUE);
        }
        installBounds();
    }

    private static boolean exists(String id) {
        return GameRulesTypesAccessor.vbp$types().containsKey(new GameRules.Key<>(id, GameRules.Category.MISC));
    }

    private static void registerBoolean(String id, GameRules.Category category, boolean def) {
        if (exists(id)) {
            VBParity.LOG.info("Game rule {} already registered by another mod; using it", id);
            return;
        }
        GameRules.register(id, category, GameRules.BooleanValue.create(def));
        REGISTERED_BY_US.add(id);
    }

    private static void registerInteger(String id, GameRules.Category category, int def, int min, int max) {
        if (exists(id)) {
            VBParity.LOG.info("Game rule {} already registered by another mod; using it", id);
            return;
        }
        GameRules.Type<GameRules.IntegerValue> type = GameRules.IntegerValue.create(def);
        GameRules.register(id, category, type);
        BOUNDS.put(type, new int[] {min, max});
        ((GameRuleTypeAccessor) type).vbp$setArgument(() -> IntegerArgumentType.integer(min, max));
        REGISTERED_BY_US.add(id);
    }

    public static boolean registeredByUs(String id) {
        return REGISTERED_BY_US.contains(id);
    }

    public static void yieldToOtherMod(String id) {
        REGISTERED_BY_US.remove(id);
    }

    /** Puts the native bounds on every integer rule that has them natively (SYS-17). */
    private static void installBounds() {
        if (boundsInstalled) {
            return;
        }
        boundsInstalled = true;
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitInteger(GameRules.Key<GameRules.IntegerValue> key, GameRules.Type<GameRules.IntegerValue> type) {
                GameRuleIds.Rename rename = GameRuleIds.byLegacy(key.getId());
                if (rename != null && rename.hasBounds()) {
                    BOUNDS.put(type, new int[] {rename.min(), rename.max()});
                    bound(type, rename.min(), rename.max());
                }
            }
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void bound(GameRules.Type<?> type, int min, int max) {
        GameRuleTypeAccessor accessor = (GameRuleTypeAccessor) type;
        Supplier<ArgumentType<?>> original = accessor.vbp$argument();
        accessor.vbp$setArgument(() -> idsOn() ? IntegerArgumentType.integer(min, max) : original.get());
    }

    static boolean idsOn() {
        return on(ParityConfig.NATIVE_GAMERULE_IDS::get);
    }

    /** Native bounds of an integer rule type, or null. */
    @Nullable
    public static int[] bounds(GameRules.Type<?> type) {
        return BOUNDS.get(type);
    }

    @Nullable
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static GameRules.Value<?> rule(GameRules rules, String id) {
        return rules.getRule((GameRules.Key) new GameRules.Key<>(id, GameRules.Category.MISC));
    }

    /** The boolean rule's value, or {@code def} when no boolean rule with this id exists. */
    public static boolean bool(GameRules rules, String id, boolean def) {
        return rule(rules, id) instanceof GameRules.BooleanValue b ? b.get() : def;
    }

    public static int integer(GameRules rules, String id, int def) {
        return rule(rules, id) instanceof GameRules.IntegerValue v ? v.get() : def;
    }

    // ---- readers, each true/native default when its switch is off ----

    public static boolean pvp(MinecraftServer server) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PVP_GAMERULE) || bool(server.getGameRules(), PVP, true);
    }

    public static boolean netherPortals(MinecraftServer server) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_NETHER_PORTAL_GAMERULE) || bool(server.getGameRules(), ALLOW_ENTERING_NETHER, true);
    }

    public static boolean commandBlocksWork(MinecraftServer server) {
        return bool(server.getGameRules(), COMMAND_BLOCKS_WORK, true);
    }

    public static boolean spawnerBlocksWork(Level level) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_SPAWNER_BLOCKS_GAMERULE) || bool(level.getGameRules(), SPAWNER_BLOCKS_WORK, true);
    }

    public static boolean playerMovementCheck(GameRules rules) {
        return !com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PLAYER_MOVEMENT_GAMERULE) || bool(rules, PLAYER_MOVEMENT_CHECK, true);
    }

    public static int fireSpreadRadius(GameRules rules) {
        return integer(rules, FIRE_SPREAD_RADIUS, 128);
    }
}
