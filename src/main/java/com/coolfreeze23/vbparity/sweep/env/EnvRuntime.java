package com.coolfreeze23.vbparity.sweep.env;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries.TimelineDef;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The per-level native environment-attribute system (26.2 {@code Level.environmentAttributes()}), built from
 * {@link EnvData}: the dimension constant layer, one positional biome layer per attribute any biome provides, a timeline
 * layer per track of the dimension's timelines (sampled on their world clock), and the weather layers where the level can
 * have weather. The client adds the lightning layers (see {@code client.EnvClient}).
 * <p>
 * {@link #system} returns null while the switch is off, before the data is known (a client on a server without the
 * add-on) or for a dimension type the data does not cover; every hook then runs the 1.21.1 code.
 */
public final class EnvRuntime {
    private static volatile EnvData serverData;
    private static volatile RegistryAccess serverDataAccess;
    /** Client data and the client hooks (set by the client class, null on a dedicated server). */
    @Nullable
    public static volatile ClientSide client;

    /** What the client side adds: its data, its clocks and its extra layers. */
    public interface ClientSide {
        @Nullable
        EnvData data();

        long clockTicks(Level level, ResourceLocation clock);

        void addLayers(Level level, EnvSystem.Builder builder);
    }

    private EnvRuntime() {
    }

    public static boolean enabled() {
        try {
            return ParityConfig.NATIVE_ENVIRONMENT_ATTRIBUTES.get();
        } catch (IllegalStateException | NullPointerException notLoaded) {
            return true;
        }
    }

    // ------------------------------------------------------------------ data

    @Nullable
    public static EnvData serverData(MinecraftServer server) {
        RegistryAccess access = server.registryAccess();
        EnvData data = serverData;
        if (data == null || serverDataAccess != access) {
            synchronized (EnvRuntime.class) {
                data = serverData;
                if (data == null || serverDataAccess != access) {
                    data = EnvData.build(access);
                    serverData = data;
                    serverDataAccess = access;
                }
            }
        }
        return data;
    }

    /** Called when datapacks (and so tags, timelines and their data) are reloaded. */
    public static void invalidateServerData() {
        synchronized (EnvRuntime.class) {
            serverData = null;
            serverDataAccess = null;
        }
    }

    @Nullable
    public static EnvData data(Level level) {
        if (level.isClientSide()) {
            ClientSide side = client;
            return side == null ? null : side.data();
        }
        MinecraftServer server = level.getServer();
        return server == null ? null : serverData(server);
    }

    @Nullable
    public static EnvData.DimEnv dimension(Level level) {
        EnvData data = data(level);
        if (data == null) {
            return null;
        }
        return level.dimensionTypeRegistration().unwrapKey().map(k -> data.dimensions.get(k.location())).orElse(null);
    }

    // ------------------------------------------------------------------ systems

    /** The level's environment-attribute system, or null when the 1.21.1 code applies (switch off, no data). */
    @Nullable
    public static EnvSystem system(Level level) {
        if (!enabled()) {
            return null;
        }
        EnvData data = data(level);
        if (data == null) {
            return null;
        }
        LevelEnvDuck duck = (LevelEnvDuck) level;
        if (duck.vbparity$envData() == data) {
            return duck.vbparity$envSystem();
        }
        EnvData.DimEnv dim = level.dimensionTypeRegistration().unwrapKey().map(k -> data.dimensions.get(k.location())).orElse(null);
        EnvSystem system = dim == null ? null : build(level, data, dim);
        duck.vbparity$setEnv(data, system);
        return system;
    }

    /** The system only where the client renders this dimension through the attributes (see {@link EnvData.DimEnv#visuals}). */
    @Nullable
    public static EnvSystem visualSystem(Level level) {
        EnvData.DimEnv dim = dimension(level);
        return dim == null || !dim.visuals() ? null : system(level);
    }

    /** Native invalidateTickCache: at the start of each level tick and when a clock changes. */
    public static void invalidateTick(Level level) {
        EnvSystem system = ((LevelEnvDuck) level).vbparity$envSystem();
        if (system != null) {
            system.invalidateTickCache();
        }
    }

    public static void invalidateAllTicks(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            invalidateTick(level);
        }
    }

    private static EnvSystem build(Level level, EnvData data, EnvData.DimEnv dim) {
        return layers(level, data, dim).build();
    }

    private static EnvSystem.Builder layers(Level level, EnvData data, EnvData.DimEnv dim) {
        EnvSystem.Builder builder = EnvSystem.builder();
        builder.addConstantLayer(dim.attributes());
        addBiomeLayer(builder, level, data);
        EnvClocks clocks = clock -> clockTicks(level, clock);
        for (ResourceLocation id : dim.timelines()) {
            TimelineDef timeline = data.timelines.get(id);
            ResourceLocation clock = data.timelineClocks.get(id);
            if (timeline != null && clock != null) {
                builder.addTimelineLayer(timeline, clock, clocks);
            }
        }
        if (canHaveWeather(level)) {
            WeatherAttributes.addBuiltinLayers(builder, WeatherAttributes.WeatherAccess.from(level));
        }
        if (level.isClientSide()) {
            ClientSide side = client;
            if (side != null) {
                side.addLayers(level, builder);
            }
        }
        return builder;
    }

    /**
     * Replaces a level's system with its normal layers plus one constant layer on top (applied last), until
     * {@link #clearOverride}. Lets tests and add-ons check that the hooks follow the attribute values.
     */
    public static void override(Level level, EnvAttributeMap top) {
        EnvData data = data(level);
        EnvData.DimEnv dim = dimension(level);
        if (data == null || dim == null) {
            throw new IllegalStateException("no environment data for " + level.dimension().location());
        }
        EnvSystem.Builder builder = layers(level, data, dim);
        builder.addConstantLayer(top);
        ((LevelEnvDuck) level).vbparity$setEnv(data, builder.build());
    }

    public static void clearOverride(Level level) {
        ((LevelEnvDuck) level).vbparity$setEnv(null, null);
    }

    /** Native Level.canHaveWeather. */
    public static boolean canHaveWeather(Level level) {
        return level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling() && level.dimension() != Level.END;
    }

    private static void addBiomeLayer(EnvSystem.Builder builder, Level level, EnvData data) {
        Set<EnvAttribute<?>> provided = new HashSet<>();
        data.biomes.values().forEach(map -> provided.addAll(map.keySet()));
        Function<Holder<Biome>, EnvAttributeMap> lookup = holder ->
                holder.unwrapKey().map(ResourceKey::location).map(data.biomes::get).orElse(EnvAttributeMap.EMPTY);
        for (EnvAttribute<?> attribute : provided) {
            addBiomeLayerForAttribute(builder, attribute, level, lookup);
        }
    }

    private static <Value> void addBiomeLayerForAttribute(EnvSystem.Builder builder, EnvAttribute<Value> attribute, Level level,
                                                          Function<Holder<Biome>, EnvAttributeMap> lookup) {
        builder.addPositionalLayer(attribute, (baseValue, pos, biomeWeights) -> {
            if (biomeWeights != null && attribute.isSpatiallyInterpolated()) {
                return biomeWeights.applyAttributeLayer(attribute, baseValue);
            }
            BiomeManager biomes = level.getBiomeManager();
            Holder<Biome> biome = biomes.getNoiseBiomeAtPosition(pos.x, pos.y, pos.z);
            EnvAttributeMap map = lookup.apply(biome);
            return map == null ? baseValue : map.applyModifier(attribute, baseValue);
        });
    }

    /** The biome attribute map of a biome holder (for the client's spatial interpolator). */
    public static EnvAttributeMap biomeAttributes(EnvData data, Holder<Biome> biome) {
        EnvAttributeMap map = biome.unwrapKey().map(k -> data.biomes.get(k.location())).orElse(null);
        return map == null ? EnvAttributeMap.EMPTY : map;
    }

    /** Native ClockManager.getTotalTicks: the overworld clock is the 1.21.1 day time, the End clock the add-on's. */
    public static long clockTicks(Level level, ResourceLocation clock) {
        if (level.isClientSide()) {
            ClientSide side = client;
            return side == null ? level.getDayTime() : side.clockTicks(level, clock);
        }
        MinecraftServer server = level.getServer();
        if (server == null) {
            return 0L;
        }
        ServerLevel overworld = server.overworld();
        if (clock.equals(TimeRegistries.OVERWORLD.location())) {
            return overworld != null ? overworld.getDayTime() : level.getDayTime();
        }
        if (overworld == null) {
            // Still creating the overworld: nothing has advanced yet.
            return 0L;
        }
        if (clock.equals(TimeRegistries.THE_END.location())) {
            return EndClock.data(server).totalTicks;
        }
        return ServerClocks.getTotalTicks(server, ResourceKey.create(TimeRegistries.WORLD_CLOCK, clock));
    }

    // ------------------------------------------------------------------ value helpers for the hooks

    /** The positional value at a block centre, or the given 1.21.1 fallback when the system does not apply. */
    public static <Value> Value value(Level level, EnvAttribute<Value> attribute, BlockPos pos, Value fallback) {
        EnvSystem system = system(level);
        return system == null ? fallback : system.getValue(attribute, pos);
    }

    public static <Value> Value value(Level level, EnvAttribute<Value> attribute, Vec3 pos, Value fallback) {
        EnvSystem system = system(level);
        return system == null ? fallback : system.getValue(attribute, pos);
    }

    public static <Value> Value dimensionValue(Level level, EnvAttribute<Value> attribute, Value fallback) {
        EnvSystem system = system(level);
        return system == null ? fallback : system.getDimensionValue(attribute);
    }

    /** True when the hooks use the attribute system for this level (so 1.21.1 fallbacks need not be computed). */
    public static boolean active(Level level) {
        return system(level) != null;
    }

    static void log(String message, Object... args) {
        VBParity.LOG.debug(message, args);
    }
}
