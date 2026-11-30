package com.coolfreeze23.vbparity.vui.debug;

import com.coolfreeze23.vbparity.vui.NativeOptions;
import com.coolfreeze23.vbparity.vui.mixin.client.MinecraftDebugAccessor;
import com.coolfreeze23.vbparity.vui.options.NativeOptionEnums.TextureFilteringMethod;
import com.mojang.blaze3d.platform.GlUtil;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Native 26.2 DebugScreenEntries: every id, its category, whether it shows with reduced debug info, the default and
 * performance profiles, and each entry's lines (native text, fed from the 1.21.1 data that carries the same values).
 */
public final class NativeDebugEntries {
    private NativeDebugEntries() {
    }

    /** Native DebugScreenDisplayer. */
    public interface Displayer {
        void addPriorityLine(String line);

        void addLine(String line);

        void addToGroup(ResourceLocation group, Collection<String> lines);

        void addToGroup(ResourceLocation group, String line);
    }

    @FunctionalInterface
    public interface Display {
        void display(Displayer displayer, Level serverOrClientLevel, LevelChunk clientChunk, LevelChunk serverChunk);
    }

    public enum Category {
        SCREEN_TEXT("debug.options.category.text", 1.0F),
        RENDERER("debug.options.category.renderer", 2.0F);

        public final Component label;
        public final float sortKey;

        Category(String key, float sortKey) {
            this.label = Component.translatable(key);
            this.sortKey = sortKey;
        }
    }

    public record Entry(ResourceLocation id, Category category, boolean allowedWhenReduced, Display display) {
        public boolean isAllowed(boolean reducedDebugInfo) {
            return this.allowedWhenReduced || !reducedDebugInfo;
        }
    }

    private static final Map<ResourceLocation, Entry> ENTRIES = new LinkedHashMap<>();

    private static ResourceLocation text(String id, boolean reduced, Display display) {
        ResourceLocation key = ResourceLocation.withDefaultNamespace(id);
        ENTRIES.put(key, new Entry(key, Category.SCREEN_TEXT, reduced, display));
        return key;
    }

    private static ResourceLocation renderer(String id) {
        ResourceLocation key = ResourceLocation.withDefaultNamespace(id);
        ENTRIES.put(key, new Entry(key, Category.RENDERER, false, (d, l, c, s) -> {
        }));
        return key;
    }

    private static final ResourceLocation MEMORY_GROUP = ResourceLocation.withDefaultNamespace("memory");
    private static final ResourceLocation SYSTEM_GROUP = ResourceLocation.withDefaultNamespace("system");
    private static final ResourceLocation POSITION_GROUP = ResourceLocation.withDefaultNamespace("position");
    private static final ResourceLocation LIGHT_GROUP = ResourceLocation.withDefaultNamespace("light");
    private static final ResourceLocation HEIGHTMAP_GROUP = ResourceLocation.withDefaultNamespace("heightmaps");
    private static final ResourceLocation BLOCK_GROUP = ResourceLocation.withDefaultNamespace("looking_at_block");
    private static final ResourceLocation FLUID_GROUP = ResourceLocation.withDefaultNamespace("looking_at_fluid");
    private static final ResourceLocation ENTITY_GROUP = ResourceLocation.withDefaultNamespace("looking_at_entity");
    private static final ResourceLocation CHUNK_GENERATION_GROUP = ResourceLocation.withDefaultNamespace("chunk_generation");
    private static final AllocationRate ALLOCATION_RATE = new AllocationRate();
    private static final MemoryMXBean MEMORY_BEAN = ManagementFactory.getMemoryMXBean();
    private static final List<String> chunkGeneration = new ArrayList<>();
    private static BlockPos chunkGenerationPos;
    private static final Map<Heightmap.Types, String> HEIGHTMAP_NAMES = Util.make(new EnumMap<>(Heightmap.Types.class), m -> {
        m.put(Heightmap.Types.WORLD_SURFACE_WG, "SW");
        m.put(Heightmap.Types.WORLD_SURFACE, "S");
        m.put(Heightmap.Types.OCEAN_FLOOR_WG, "OW");
        m.put(Heightmap.Types.OCEAN_FLOOR, "O");
        m.put(Heightmap.Types.MOTION_BLOCKING, "M");
        m.put(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, "ML");
    });
    /** Native MobCategory.getDebugAbbreviation (the 1.21.1 categories, by name). */
    private static final Map<String, String> MOB_ABBREVIATIONS = Map.of(
        "monster", "MO", "creature", "C", "ambient", "AM", "axolotls", "AX", "underground_water_creature", "UWC",
        "water_creature", "WC", "water_ambient", "WA", "misc", "MI");

    public static final ResourceLocation GAME_VERSION = text("game_version", true, (d, level, c, s) -> d.addPriorityLine(
        "Minecraft " + SharedConstants.getCurrentVersion().getName() + " (" + Minecraft.getInstance().getLaunchedVersion() + "/"
            + ClientBrandRetriever.getClientModName() + ")"));
    public static final ResourceLocation FPS = text("fps", true, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        int limit = ((MinecraftDebugAccessor) mc).vbp$getFramerateLimit();
        // GlSurface supports FIFO (vsync) and IMMEDIATE, the present mode native prints.
        String present = mc.options.enableVsync().get() ? " (fifo)" : " (immediate)";
        d.addPriorityLine(String.format(Locale.ROOT, "%d fps T: %s%s", mc.getFps(), limit == 260 ? "inf" : limit, present));
    });
    public static final ResourceLocation TPS = text("tps", true, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener listener = mc.getConnection();
        if (listener == null || level == null) {
            return;
        }
        Connection connection = listener.getConnection();
        float sent = connection.getAverageSentPackets();
        float received = connection.getAverageReceivedPackets();
        TickRateManager tickRate = level.tickRateManager();
        String status = tickRate.isSteppingForward() ? " (frozen - stepping)" : tickRate.isFrozen() ? " (frozen)" : "";
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            ServerTickRateManager serverRate = server.tickRateManager();
            boolean sprinting = serverRate.isSprinting();
            if (sprinting) {
                status = " (sprinting)";
            }
            String target = sprinting ? "-" : String.format(Locale.ROOT, "%.1f", tickRate.millisecondsPerTick());
            d.addLine(String.format(Locale.ROOT, "Integrated server @ %.1f/%s ms%s, %.0f tx, %.0f rx", server.getCurrentSmoothedTickTime(), target,
                status, sent, received));
        } else {
            d.addLine(String.format(Locale.ROOT, "\"%s\" server%s, %.0f tx, %.0f rx", listener.serverBrand(), status, sent, received));
        }
    });
    public static final ResourceLocation MEMORY = text("memory", true, (d, level, c, s) -> {
        long max = Runtime.getRuntime().maxMemory();
        long total = Runtime.getRuntime().totalMemory();
        long free = Runtime.getRuntime().freeMemory();
        long used = total - free;
        d.addToGroup(MEMORY_GROUP, List.of(
            String.format(Locale.ROOT, "Mem: %2d%% %03d/%03dMiB", used * 100L / max, mib(used), mib(max)),
            String.format(Locale.ROOT, "Allocation rate: %03dMiB/s", mib(ALLOCATION_RATE.bytesAllocatedPerSecond(used))),
            String.format(Locale.ROOT, "Allocated: %2d%% %03dMiB", total * 100L / max, mib(total))));
    });
    public static final ResourceLocation DETAILED_MEMORY = text("detailed_memory", true, (d, level, c, s) -> d.addToGroup(MEMORY_GROUP, List.of(
        memoryUsage(MEMORY_BEAN.getHeapMemoryUsage(), "heap"), memoryUsage(MEMORY_BEAN.getNonHeapMemoryUsage(), "non-heap"))));
    public static final ResourceLocation SYSTEM_SPECS = text("system_specs", true, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        String renderer = GlUtil.getRenderer();
        String vendor = GlUtil.getVendor();
        String version = GlUtil.getOpenGLVersion();
        d.addToGroup(SYSTEM_GROUP, List.of(
            String.format(Locale.ROOT, "Java: %s", System.getProperty("java.version")),
            String.format(Locale.ROOT, "CPU: %s", GlUtil.getCpuInfo()),
            String.format(Locale.ROOT, "Display: %dx%d (%s)", mc.getWindow().getWidth(), mc.getWindow().getHeight(), vendor),
            String.format(Locale.ROOT, "%s%s", renderer, deviceType(renderer.toLowerCase(Locale.ROOT), vendor.toLowerCase(Locale.ROOT))),
            String.format(Locale.ROOT, "%s %s", "OpenGL", version.lines().findFirst().orElse(version))));
    });
    public static final ResourceLocation LOOKING_AT_BLOCK_STATE = text("looking_at_block_state", false, (d, level, c, s) -> lookingAt(d, false, true));
    public static final ResourceLocation LOOKING_AT_BLOCK_TAGS = text("looking_at_block_tags", false, (d, level, c, s) -> lookingAt(d, false, false));
    public static final ResourceLocation LOOKING_AT_FLUID_STATE = text("looking_at_fluid_state", false, (d, level, c, s) -> lookingAt(d, true, true));
    public static final ResourceLocation LOOKING_AT_FLUID_TAGS = text("looking_at_fluid_tags", false, (d, level, c, s) -> lookingAt(d, true, false));
    public static final ResourceLocation LOOKING_AT_ENTITY = text("looking_at_entity", false, (d, level, c, s) -> {
        Entity entity = Minecraft.getInstance().crosshairPickEntity;
        List<String> result = new ArrayList<>();
        if (entity != null) {
            result.add(ChatFormatting.UNDERLINE + "Targeted Entity");
            result.add(String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType())));
        }
        d.addToGroup(ENTITY_GROUP, result);
    });
    public static final ResourceLocation LOOKING_AT_ENTITY_TAGS = text("looking_at_entity_tags", false, (d, level, c, s) -> {
        Entity entity = Minecraft.getInstance().crosshairPickEntity;
        List<String> result = new ArrayList<>();
        if (entity != null) {
            entity.getType().builtInRegistryHolder().tags().forEach(t -> result.add("#" + t.location()));
        }
        d.addToGroup(ENTITY_GROUP, result);
    });
    public static final ResourceLocation CHUNK_RENDER_STATS = text("chunk_render_stats", true, (d, level, c, s) -> {
        String stats = Minecraft.getInstance().levelRenderer.getSectionStatistics();
        if (stats != null) {
            d.addLine(stats);
        }
    });
    public static final ResourceLocation CHUNK_GENERATION_STATS = text("chunk_generation_stats", false, (d, level, c, serverChunk) -> {
        Entity entity = Minecraft.getInstance().getCameraEntity();
        if (entity != null && level instanceof ServerLevel serverLevel) {
            BlockPos feet = entity.blockPosition();
            if (!feet.equals(chunkGenerationPos)) {
                chunkGeneration.clear();
                chunkGenerationPos = feet;
                ServerChunkCache source = serverLevel.getChunkSource();
                source.getGenerator().addDebugScreenInfo(chunkGeneration, source.randomState(), feet);
                source.getGenerator().getBiomeSource().addDebugInfo(chunkGeneration, feet, source.randomState().sampler());
                if (serverChunk != null && serverChunk.isOldNoiseGeneration()) {
                    chunkGeneration.add("Blending: Old");
                }
            }
            d.addToGroup(CHUNK_GENERATION_GROUP, chunkGeneration);
        }
    });
    public static final ResourceLocation ENTITY_RENDER_STATS = text("entity_render_stats", true, (d, level, c, s) -> {
        String stats = Minecraft.getInstance().levelRenderer.getEntityStatistics();
        if (stats != null) {
            // Native counts no culled entities ("B: n" was dropped with the render-state extraction).
            d.addLine(stats.replaceAll(", B: \\d+", ""));
        }
    });
    public static final ResourceLocation PARTICLE_RENDER_STATS = text("particle_render_stats", false, (d, level, c, s) ->
        d.addLine("P: " + Minecraft.getInstance().particleEngine.countParticles()));
    public static final ResourceLocation CHUNK_SOURCE_STATS = text("chunk_source_stats", true, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            d.addLine(mc.level.gatherChunkSourceStats());
        }
        if (level != null && level != mc.level) {
            d.addLine(level.gatherChunkSourceStats());
        }
    });
    public static final ResourceLocation PLAYER_POSITION = text("player_position", false, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.getCameraEntity();
        if (entity == null || mc.level == null) {
            return;
        }
        BlockPos feet = entity.blockPosition();
        ChunkPos chunk = new ChunkPos(feet);
        Direction direction = entity.getDirection();
        String face = switch (direction) {
            case NORTH -> "Towards negative Z";
            case SOUTH -> "Towards positive Z";
            case WEST -> "Towards negative X";
            case EAST -> "Towards positive X";
            default -> "Invalid";
        };
        LongSet forced = level instanceof ServerLevel serverLevel ? serverLevel.getForcedChunks() : LongSets.EMPTY_SET;
        d.addToGroup(POSITION_GROUP, List.of(
            String.format(Locale.ROOT, "XYZ: %.3f / %.5f / %.3f", entity.getX(), entity.getY(), entity.getZ()),
            String.format(Locale.ROOT, "Block: %d %d %d", feet.getX(), feet.getY(), feet.getZ()),
            String.format(Locale.ROOT, "Chunk: %d %d %d [%d %d in r.%d.%d.mca]", chunk.x, SectionPos.blockToSectionCoord(feet.getY()), chunk.z,
                chunk.getRegionLocalX(), chunk.getRegionLocalZ(), chunk.getRegionX(), chunk.getRegionZ()),
            String.format(Locale.ROOT, "Facing: %s (%s) (%.1f / %.1f)", direction, face, Mth.wrapDegrees(entity.getYRot()), Mth.wrapDegrees(entity.getXRot())),
            mc.level.dimension().location() + " FC: " + forced.size()));
    });
    public static final ResourceLocation PLAYER_SECTION_POSITION = text("player_section_position", true, (d, level, c, s) -> {
        Entity entity = Minecraft.getInstance().getCameraEntity();
        if (entity != null) {
            BlockPos feet = entity.blockPosition();
            d.addToGroup(POSITION_GROUP, String.format(Locale.ROOT, "Section-relative: %02d %02d %02d", feet.getX() & 15, feet.getY() & 15, feet.getZ() & 15));
        }
    });
    public static final ResourceLocation LIGHT_LEVELS = text("light_levels", false, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.getCameraEntity();
        if (entity != null && mc.level != null) {
            BlockPos feet = entity.blockPosition();
            int raw = mc.level.getChunkSource().getLightEngine().getRawBrightness(feet, 0);
            int sky = mc.level.getBrightness(LightLayer.SKY, feet);
            int block = mc.level.getBrightness(LightLayer.BLOCK, feet);
            d.addToGroup(LIGHT_GROUP, "Client Light: " + raw + " (" + sky + " sky, " + block + " block)");
        }
    });
    public static final ResourceLocation HEIGHTMAP = text("heightmap", false, (d, level, clientChunk, serverChunk) -> {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.getCameraEntity();
        if (entity == null || mc.level == null || clientChunk == null) {
            return;
        }
        BlockPos feet = entity.blockPosition();
        List<String> result = new ArrayList<>();
        StringBuilder line = new StringBuilder("CH");
        for (Heightmap.Types type : Heightmap.Types.values()) {
            if (type.sendToClient()) {
                line.append(" ").append(HEIGHTMAP_NAMES.get(type)).append(": ").append(clientChunk.getHeight(type, feet.getX(), feet.getZ()));
            }
        }
        result.add(line.toString());
        line.setLength(0);
        line.append("SH");
        for (Heightmap.Types type : Heightmap.Types.values()) {
            if (type.keepAfterWorldgen()) {
                line.append(" ").append(HEIGHTMAP_NAMES.get(type)).append(": ");
                line.append(serverChunk != null ? String.valueOf(serverChunk.getHeight(type, feet.getX(), feet.getZ())) : "??");
            }
        }
        result.add(line.toString());
        d.addToGroup(HEIGHTMAP_GROUP, result);
    });
    public static final ResourceLocation BIOME = text("biome", false, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.getCameraEntity();
        if (entity != null && mc.level != null) {
            BlockPos feet = entity.blockPosition();
            if (feet.getY() >= mc.level.getMinBuildHeight() && feet.getY() < mc.level.getMaxBuildHeight()) {
                d.addLine("Biome: " + printBiome(mc.level.getBiome(feet)));
            }
        }
    });
    public static final ResourceLocation LOCAL_DIFFICULTY = text("local_difficulty", false, (d, level, c, serverChunk) -> {
        Entity entity = Minecraft.getInstance().getCameraEntity();
        if (entity != null && serverChunk != null && level instanceof ServerLevel serverLevel) {
            BlockPos feet = entity.blockPosition();
            if (feet.getY() >= serverLevel.getMinBuildHeight() && feet.getY() < serverLevel.getMaxBuildHeight()) {
                DifficultyInstance difficulty = new DifficultyInstance(serverLevel.getDifficulty(), serverLevel.getDayTime(), serverChunk.getInhabitedTime(),
                    serverLevel.getMoonBrightness());
                d.addLine(String.format(Locale.ROOT, "Local Difficulty: %.2f // %.2f", difficulty.getEffectiveDifficulty(), difficulty.getSpecialMultiplier()));
            }
        }
    });
    /** Native: periods of the overworld day timeline = whole 24000-tick days of the day clock. */
    public static final ResourceLocation DAY_COUNT = text("day_count", false, (d, level, c, s) -> {
        if (level != null) {
            d.addLine("Day #" + level.getDayTime() / 24000L);
        }
    });
    public static final ResourceLocation ENTITY_SPAWN_COUNTS = text("entity_spawn_counts", false, (d, level, c, s) -> {
        if (Minecraft.getInstance().getCameraEntity() != null && level instanceof ServerLevel serverLevel) {
            NaturalSpawner.SpawnState state = serverLevel.getChunkSource().getLastSpawnState();
            if (state != null) {
                Object2IntMap<MobCategory> counts = state.getMobCategoryCounts();
                d.addLine("SC: " + state.getSpawnableChunkCount() + ", " + Stream.of(MobCategory.values())
                    .map(cat -> MOB_ABBREVIATIONS.getOrDefault(cat.getName(), cat.getName()) + ": " + counts.getInt(cat))
                    .collect(Collectors.joining(", ")));
            }
        }
    });
    public static final ResourceLocation SOUND_MOOD = text("sound_mood", false, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            d.addLine(mc.getSoundManager().getDebugString() + String.format(Locale.ROOT, " (Mood %d%%)", Math.round(mc.player.getCurrentMood() * 100.0F)));
        }
    });
    public static final ResourceLocation SOUND_CACHE = text("sound_cache", true, (d, level, c, s) -> {
        long[] counter = SoundCacheStats.count();
        d.addLine(String.format(Locale.ROOT, "Sound cache: %d buffers, %d MiB", counter[0], Mth.ceil(counter[1] / 1024.0 / 1024.0)));
    });
    public static final ResourceLocation POST_EFFECT = text("post_effect", false, (d, level, c, s) -> {
        PostChain chain = Minecraft.getInstance().gameRenderer.currentEffect();
        if (chain != null) {
            d.addLine("Post: " + postEffectId(chain.getName()));
        }
    });
    public static final ResourceLocation ENTITY_HITBOXES = renderer("entity_hitboxes");
    public static final ResourceLocation CHUNK_BORDERS = renderer("chunk_borders");
    public static final ResourceLocation THREE_DIMENSIONAL_CROSSHAIR = renderer("3d_crosshair");
    public static final ResourceLocation CHUNK_SECTION_PATHS = renderer("chunk_section_paths");
    public static final ResourceLocation GPU_UTILIZATION = text("gpu_utilization", true, (d, level, c, s) -> {
        double gpu = Minecraft.getInstance().getGpuUtilization();
        d.addLine("GPU: " + (gpu > 100.0 ? ChatFormatting.RED + "100%" : Math.round(gpu) + "%"));
    });
    public static final ResourceLocation SIMPLE_PERFORMANCE_IMPACTORS = text("simple_performance_impactors", true, (d, level, c, s) -> {
        Minecraft mc = Minecraft.getInstance();
        CloudStatus clouds = mc.options.cloudStatus().get();
        d.addLine(String.format(Locale.ROOT, "%s%sB: %d",
            NativeOptions.IMPROVED_TRANSPARENCY.get() ? "improved-transparency " : "",
            clouds == CloudStatus.OFF ? "" : clouds == CloudStatus.FAST ? "fast-clouds " : "fancy-clouds ",
            mc.options.biomeBlendRadius().get()));
        TextureFilteringMethod method = NativeOptions.TEXTURE_FILTERING.get();
        if (method == TextureFilteringMethod.ANISOTROPIC) {
            d.addLine(String.format(Locale.ROOT, "Filtering: %s %dx", method.caption().getString(), NativeOptions.maxAnisotropyValue()));
        } else {
            d.addLine(String.format(Locale.ROOT, "Filtering: %s", method.caption().getString()));
        }
    });
    public static final ResourceLocation CHUNK_SECTION_OCTREE = renderer("chunk_section_octree");
    public static final ResourceLocation VISUALIZE_WATER_LEVELS = renderer("visualize_water_levels");
    public static final ResourceLocation VISUALIZE_HEIGHTMAP = renderer("visualize_heightmap");
    public static final ResourceLocation VISUALIZE_COLLISION_BOXES = renderer("visualize_collision_boxes");
    public static final ResourceLocation VISUALIZE_ENTITY_SUPPORTING_BLOCKS = renderer("visualize_entity_supporting_blocks");
    public static final ResourceLocation VISUALIZE_BLOCK_LIGHT_LEVELS = renderer("visualize_block_light_levels");
    public static final ResourceLocation VISUALIZE_SKY_LIGHT_LEVELS = renderer("visualize_sky_light_levels");
    public static final ResourceLocation VISUALIZE_SOLID_FACES = renderer("visualize_solid_faces");
    public static final ResourceLocation VISUALIZE_CHUNKS_ON_SERVER = renderer("visualize_chunks_on_server");
    public static final ResourceLocation VISUALIZE_SKY_LIGHT_SECTIONS = renderer("visualize_sky_light_sections");
    public static final ResourceLocation CHUNK_SECTION_VISIBILITY = renderer("chunk_section_visibility");

    public static final Map<DebugProfile, Map<ResourceLocation, DebugEntryStatus>> PROFILES = Map.of(
        DebugProfile.DEFAULT, Map.of(
            THREE_DIMENSIONAL_CROSSHAIR, DebugEntryStatus.IN_OVERLAY,
            GAME_VERSION, DebugEntryStatus.IN_OVERLAY,
            TPS, DebugEntryStatus.IN_OVERLAY,
            FPS, DebugEntryStatus.IN_OVERLAY,
            MEMORY, DebugEntryStatus.IN_OVERLAY,
            SYSTEM_SPECS, DebugEntryStatus.IN_OVERLAY,
            PLAYER_POSITION, DebugEntryStatus.IN_OVERLAY,
            PLAYER_SECTION_POSITION, DebugEntryStatus.IN_OVERLAY,
            SIMPLE_PERFORMANCE_IMPACTORS, DebugEntryStatus.IN_OVERLAY),
        DebugProfile.PERFORMANCE, Map.of(
            TPS, DebugEntryStatus.IN_OVERLAY,
            FPS, DebugEntryStatus.ALWAYS_ON,
            GPU_UTILIZATION, DebugEntryStatus.IN_OVERLAY,
            MEMORY, DebugEntryStatus.IN_OVERLAY,
            SIMPLE_PERFORMANCE_IMPACTORS, DebugEntryStatus.IN_OVERLAY));

    public static Map<ResourceLocation, Entry> allEntries() {
        return ENTRIES;
    }

    public static Entry get(ResourceLocation id) {
        return ENTRIES.get(id);
    }

    private static void lookingAt(Displayer d, boolean fluid, boolean state) {
        Minecraft mc = Minecraft.getInstance();
        Entity camera = mc.getCameraEntity();
        if (camera == null || mc.level == null) {
            return;
        }
        HitResult hit = camera.pick(20.0, 0.0F, fluid);
        List<String> result = new ArrayList<>();
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = ((BlockHitResult) hit).getBlockPos();
            if (fluid) {
                FluidState fs = mc.level.getFluidState(pos);
                if (state) {
                    result.add(ChatFormatting.UNDERLINE + "Targeted Fluid: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
                    result.add(String.valueOf(BuiltInRegistries.FLUID.getKey(fs.getType())));
                    addProperties(result, fs);
                } else {
                    fs.getTags().map(t -> "#" + t.location()).forEach(result::add);
                }
            } else {
                BlockState bs = mc.level.getBlockState(pos);
                if (state) {
                    result.add(ChatFormatting.UNDERLINE + "Targeted Block: " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
                    result.add(String.valueOf(BuiltInRegistries.BLOCK.getKey(bs.getBlock())));
                    addProperties(result, bs);
                } else {
                    bs.getTags().map(t -> "#" + t.location()).forEach(result::add);
                }
            }
        }
        d.addToGroup(fluid ? FLUID_GROUP : BLOCK_GROUP, result);
    }

    private static void addProperties(List<String> result, StateHolder<?, ?> holder) {
        for (Map.Entry<Property<?>, Comparable<?>> entry : holder.getValues().entrySet()) {
            Property<?> property = entry.getKey();
            Comparable<?> value = entry.getValue();
            String name = Util.getPropertyName(property, value);
            if (Boolean.TRUE.equals(value)) {
                name = ChatFormatting.GREEN + name;
            } else if (Boolean.FALSE.equals(value)) {
                name = ChatFormatting.RED + name;
            }
            result.add(property.getName() + ": " + name);
        }
    }

    private static String printBiome(Holder<Biome> biome) {
        return biome.unwrap().map(key -> key.location().toString(), b -> "[unregistered " + b + "]");
    }

    /** 1.21.1 names a post chain by its file ("minecraft:shaders/post/spider.json"); native by its id ("minecraft:spider"). */
    static String postEffectId(String name) {
        ResourceLocation id = ResourceLocation.tryParse(name);
        if (id != null && id.getPath().startsWith("shaders/post/") && id.getPath().endsWith(".json")) {
            String path = id.getPath();
            return id.getNamespace() + ":" + path.substring("shaders/post/".length(), path.length() - ".json".length());
        }
        return name;
    }

    private static String deviceType(String renderer, String vendor) {
        if (vendor.contains("intel")) {
            return renderer.contains("arc") ? " (dGPU)" : " (iGPU)";
        }
        if (renderer.contains("mesa offscreen") || renderer.contains("llvmpipe")) {
            return " (software)";
        }
        return renderer.contains("virtgl") ? " (vGPU)" : "";
    }

    private static long mib(long bytes) {
        return bytes / 1024L / 1024L;
    }

    private static String memoryUsage(MemoryUsage usage, String type) {
        return String.format(Locale.ROOT, "Memory (%s): i=%03dMiB u=%03dMiB c=%03dMiB m=%03dMiB", type, mib(usage.getInit()), mib(usage.getUsed()),
            mib(usage.getCommitted()), mib(usage.getMax()));
    }

    /** Native DebugEntryMemory.AllocationRateCalculator. */
    private static final class AllocationRate {
        private static final List<GarbageCollectorMXBean> GC_MBEANS = ManagementFactory.getGarbageCollectorMXBeans();
        private long lastTime;
        private long lastHeapUsage = -1L;
        private long lastGcCounts = -1L;
        private long lastRate;

        long bytesAllocatedPerSecond(long currentHeapUsage) {
            long time = System.currentTimeMillis();
            if (time - this.lastTime < 500L) {
                return this.lastRate;
            }
            long gcCounts = 0L;
            for (GarbageCollectorMXBean bean : GC_MBEANS) {
                gcCounts += bean.getCollectionCount();
            }
            if (this.lastTime != 0L && gcCounts == this.lastGcCounts) {
                double multiplier = (double) TimeUnit.SECONDS.toMillis(1L) / (time - this.lastTime);
                this.lastRate = Math.round((currentHeapUsage - this.lastHeapUsage) * multiplier);
            }
            this.lastTime = time;
            this.lastHeapUsage = currentHeapUsage;
            this.lastGcCounts = gcCounts;
            return this.lastRate;
        }
    }
}
