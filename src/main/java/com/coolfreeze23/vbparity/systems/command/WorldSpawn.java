package com.coolfreeze23.vbparity.systems.command;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-25: the current game's world respawn data ({@code LevelData.RespawnData}: dimension, position, yaw, pitch).
 * 1.21.1 keeps only an overworld position and yaw in the level data; the dimension and pitch live in the saved data
 * {@code vbparity_respawn_data} on the overworld. For an overworld spawn the position and yaw still come from the
 * vanilla level data (so 1.21.1 saves and other mods' {@code setDefaultSpawnPos} keep working), only the pitch is added.
 * Without the saved data, or with the switch off, the world spawn is the 1.21.1 one.
 */
public final class WorldSpawn {
    private static final String NAME = "vbparity_respawn_data";
    private static final ThreadLocal<Boolean> SETTING = ThreadLocal.withInitial(() -> false);

    private WorldSpawn() {
    }

    public record RespawnData(ResourceKey<Level> dimension, BlockPos pos, float yaw, float pitch) {
    }

    /** The current world respawn data, native {@code server.getRespawnData()}. */
    public static RespawnData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        Data data = ParityConfig.NATIVE_SPAWN_ROTATION.get() ? data(server) : null;
        if (data != null && data.dimension != null && !data.dimension.equals(Level.OVERWORLD) && server.getLevel(data.dimension) != null) {
            return new RespawnData(data.dimension, data.pos, data.yaw, data.pitch);
        }
        float pitch = data != null && (data.dimension == null || data.dimension.equals(Level.OVERWORLD)) ? data.pitch : 0.0F;
        return new RespawnData(Level.OVERWORLD, overworld.getSharedSpawnPos(), overworld.getSharedSpawnAngle(), pitch);
    }

    /** The level of the respawn data, native {@code MinecraftServer.findRespawnDimension()}. */
    public static ServerLevel level(MinecraftServer server) {
        ServerLevel level = server.getLevel(get(server).dimension());
        return level != null ? level : server.overworld();
    }

    /** True when the respawn data differs from the plain 1.21.1 world spawn (another dimension or a pitch). */
    public static boolean isCustom(MinecraftServer server) {
        RespawnData data = get(server);
        return !data.dimension().equals(Level.OVERWORLD) || data.pitch() != 0.0F;
    }

    /** Native {@code ServerLevel.setRespawnData}. */
    public static void set(ServerLevel level, BlockPos pos, float yaw, float pitch) {
        MinecraftServer server = level.getServer();
        Data data = data(server);
        if (level.dimension().equals(Level.OVERWORLD)) {
            SETTING.set(true);
            try {
                server.overworld().setDefaultSpawnPos(pos, yaw);
            } finally {
                SETTING.set(false);
            }
        }
        data.dimension = level.dimension();
        data.pos = pos.immutable();
        data.yaw = yaw;
        data.pitch = pitch;
        data.setDirty();
    }

    /** Someone else (a mod, the 1.21.1 command with the switch off) set the overworld spawn: the dimension and pitch reset. */
    public static void onVanillaSetSpawn(ServerLevel level) {
        if (SETTING.get() || level.getServer() == null || level.getServer().overworld() == null) {
            return;
        }
        Data data = existing(level.getServer());
        if (data != null && data.dimension != null) {
            data.dimension = null;
            data.pitch = 0.0F;
            data.setDirty();
        }
    }

    /** Native {@code DedicatedServer.isUnderSpawnProtection} on the respawn data. */
    public static boolean isUnderSpawnProtection(RespawnData data, ServerLevel level, BlockPos pos, boolean noOps, boolean isOp, int radius) {
        if (!level.dimension().equals(data.dimension()) || noOps || isOp || radius <= 0) {
            return false;
        }
        int dx = Math.abs(pos.getX() - data.pos().getX());
        int dz = Math.abs(pos.getZ() - data.pos().getZ());
        return Math.max(dx, dz) <= radius;
    }

    private static Data data(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Data.FACTORY, NAME);
    }

    @Nullable
    private static Data existing(MinecraftServer server) {
        return server.overworld().getDataStorage().get(Data.FACTORY, NAME);
    }

    static final class Data extends SavedData {
        static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load);
        @Nullable
        ResourceKey<Level> dimension;
        BlockPos pos = BlockPos.ZERO;
        float yaw;
        float pitch;

        private static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            Data data = new Data();
            if (tag.contains("dimension")) {
                ResourceLocation id = ResourceLocation.tryParse(tag.getString("dimension"));
                data.dimension = id != null ? ResourceKey.create(Registries.DIMENSION, id) : null;
                data.pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
                data.yaw = tag.getFloat("yaw");
                data.pitch = tag.getFloat("pitch");
            }
            return data;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            if (dimension != null) {
                tag.putString("dimension", dimension.location().toString());
                tag.putInt("x", pos.getX());
                tag.putInt("y", pos.getY());
                tag.putInt("z", pos.getZ());
                tag.putFloat("yaw", yaw);
                tag.putFloat("pitch", pitch);
            }
            return tag;
        }
    }
}
