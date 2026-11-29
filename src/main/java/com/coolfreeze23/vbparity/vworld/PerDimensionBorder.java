package com.coolfreeze23.vbparity.vworld;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.serialization.Dynamic;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderLerpSizePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderSizePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderWarningDelayPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderWarningDistancePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.border.BorderChangeListener;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * WORLD-22: a world border per dimension, as native {@code ServerLevel.getWorldBorder()} keeps one in each level's saved
 * data. The overworld keeps its border in level.dat (so the world still loads without this switch); every other dimension
 * stores its own in {@code <dimension>/data/vbparity_world_border.dat}. The first time a dimension loads with the switch on,
 * the shared border is copied into it with its centre divided by the dimension's coordinate scale, which is the border the
 * dimension showed until then (native's level.dat migration does the same with 8 for the Nether). Border changes go only to
 * the players in that dimension, and players get their own dimension's border on join and dimension change.
 */
public final class PerDimensionBorder extends SavedData {
    public static final String NAME = "vbparity_world_border";
    private static final SavedData.Factory<PerDimensionBorder> FACTORY =
        new SavedData.Factory<>(() -> new PerDimensionBorder(WorldBorder.DEFAULT_SETTINGS), PerDimensionBorder::load, null);

    private WorldBorder.Settings loaded;
    private WorldBorder border;

    private PerDimensionBorder(WorldBorder.Settings settings) {
        this.loaded = settings;
    }

    private static PerDimensionBorder load(CompoundTag tag, HolderLookup.Provider registries) {
        return new PerDimensionBorder(WorldBorder.Settings.read(new Dynamic<>(NbtOps.INSTANCE, tag), WorldBorder.DEFAULT_SETTINGS));
    }

    public static boolean on() {
        return WorldSwitches.on(ParityConfig.NATIVE_PER_DIMENSION_BORDER);
    }

    /** The shared (level.dat) border as this dimension showed it: centre divided by the coordinate scale. */
    public static WorldBorder.Settings migrate(WorldBorder.Settings shared, double coordinateScale) {
        CompoundTag tag = new CompoundTag();
        shared.write(tag);
        tag.putDouble("BorderCenterX", shared.getCenterX() / coordinateScale);
        tag.putDouble("BorderCenterZ", shared.getCenterZ() / coordinateScale);
        return WorldBorder.Settings.read(new Dynamic<>(NbtOps.INSTANCE, tag), WorldBorder.DEFAULT_SETTINGS);
    }

    /** Called once per non-overworld level after the server created its levels. */
    public static void attach(ServerLevel level, WorldBorder.Settings shared) {
        PerDimensionBorder data = level.getDataStorage().get(FACTORY, NAME);
        if (data == null) {
            data = new PerDimensionBorder(migrate(shared, level.dimensionType().coordinateScale()));
            level.getDataStorage().set(NAME, data);
        }
        data.border = level.getWorldBorder();
        data.border.applySettings(data.loaded);
        data.setDirty();
        listen(level);
    }

    /** Native PlayerList.addWorldborderListener: border packets go to the players in that dimension only. */
    public static void listen(ServerLevel level) {
        MinecraftServer server = level.getServer();
        var dim = level.dimension();
        level.getWorldBorder().addListener(new BorderChangeListener() {
            @Override
            public void onBorderSizeSet(WorldBorder border, double size) {
                server.getPlayerList().broadcastAll(new ClientboundSetBorderSizePacket(border), dim);
            }

            @Override
            public void onBorderSizeLerping(WorldBorder border, double oldSize, double newSize, long time) {
                server.getPlayerList().broadcastAll(new ClientboundSetBorderLerpSizePacket(border), dim);
            }

            @Override
            public void onBorderCenterSet(WorldBorder border, double x, double z) {
                server.getPlayerList().broadcastAll(new ClientboundSetBorderCenterPacket(border), dim);
            }

            @Override
            public void onBorderSetWarningTime(WorldBorder border, int warningTime) {
                server.getPlayerList().broadcastAll(new ClientboundSetBorderWarningDelayPacket(border), dim);
            }

            @Override
            public void onBorderSetWarningBlocks(WorldBorder border, int warningBlocks) {
                server.getPlayerList().broadcastAll(new ClientboundSetBorderWarningDistancePacket(border), dim);
            }

            @Override
            public void onBorderSetDamagePerBlock(WorldBorder border, double damagePerBlock) {
            }

            @Override
            public void onBorderSetDamageSafeZOne(WorldBorder border, double damageSafeZone) {
            }
        });
    }

    @Override
    public boolean isDirty() {
        return this.border != null || super.isDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        (this.border != null ? this.border.createSettings() : this.loaded).write(tag);
        return tag;
    }
}
