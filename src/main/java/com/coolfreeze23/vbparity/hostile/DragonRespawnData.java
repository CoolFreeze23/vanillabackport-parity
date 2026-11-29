package com.coolfreeze23.vbparity.hostile;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.dimension.end.DragonRespawnAnimation;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * HOS-B08: the current game saves {@code respawn_stage}, {@code respawn_time} and {@code respawn_crystals} with the
 * dragon fight. 1.21.1's fight data has no room for them, so they live in the level's
 * {@code data/vbparity_dragon_respawn.dat} under the same keys. Without the mod the file is ignored and the fight loads
 * as 1.21.1 saved it.
 */
public final class DragonRespawnData extends SavedData {
    public static final String NAME = "vbparity_dragon_respawn";

    private EndDragonFight fight;
    private CompoundTag pending;

    private DragonRespawnData(CompoundTag pending) {
        this.pending = pending;
    }

    /** Attaches the level's fight to its saved respawn state, restoring a sequence that was in progress. */
    public static void attach(ServerLevel level, EndDragonFight fight) {
        DragonRespawnData data = level.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(() -> new DragonRespawnData(null), (tag, registries) -> new DragonRespawnData(tag)), NAME);
        data.fight = fight;
        CompoundTag tag = data.pending;
        data.pending = null;
        if (tag != null) {
            read(tag, fight);
        }
    }

    /** Restores {@code respawn_stage}, {@code respawn_time} and {@code respawn_crystals} into the fight (switch on only). */
    public static void read(CompoundTag tag, EndDragonFight fight) {
        if (tag.contains("respawn_stage", Tag.TAG_STRING) && ParityConfig.on(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE)) {
            DragonRespawnAnimation stage = stageByName(tag.getString("respawn_stage"));
            if (stage != null) {
                List<UUID> ids = new ArrayList<>();
                for (Tag id : tag.getList("respawn_crystals", Tag.TAG_INT_ARRAY)) {
                    ids.add(NbtUtils.loadUUID(id));
                }
                ((DragonFightAccess) fight).vbp$restoreRespawn(stage, tag.getInt("respawn_time"), ids);
            }
        }
    }

    /** Writes the fight's respawn state, if a sequence is running (switch on only). */
    public static CompoundTag write(EndDragonFight fight, CompoundTag tag) {
        DragonFightAccess access = (DragonFightAccess) fight;
        DragonRespawnAnimation stage = access.vbp$respawnStage();
        if (stage != null && ParityConfig.on(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE)) {
            tag.putString("respawn_stage", stage.name().toLowerCase(Locale.ROOT));
            tag.putInt("respawn_time", access.vbp$respawnTime());
            ListTag crystals = new ListTag();
            for (UUID id : access.vbp$respawnCrystalIds()) {
                crystals.add(NbtUtils.createUUID(id));
            }
            tag.put("respawn_crystals", crystals);
        }
        return tag;
    }

    private static DragonRespawnAnimation stageByName(String name) {
        for (DragonRespawnAnimation stage : DragonRespawnAnimation.values()) {
            if (stage.name().toLowerCase(Locale.ROOT).equals(name)) {
                return stage;
            }
        }
        return null;
    }

    @Override
    public boolean isDirty() {
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        return this.fight == null ? tag : write(this.fight, tag);
    }
}
