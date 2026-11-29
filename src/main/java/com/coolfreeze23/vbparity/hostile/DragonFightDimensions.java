package com.coolfreeze23.vbparity.hostile;

import com.google.common.collect.MapMaker;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * HOS-B13: the current game's dimension types carry {@code has_ender_dragon_fight}, and every level whose type has it
 * runs a dragon fight. 1.21.1's dimension type is a fixed record, so the field is read and written by a wrapper around
 * {@code DimensionType.DIRECT_CODEC} and kept next to the decoded instance.
 * <p>
 * When a dimension type doesn't set the field (every 1.21.1 datapack), the 1.21.1 rule stays: only
 * {@code minecraft:the_end} with the built-in End type has a fight. The End keeps saving its fight in {@code level.dat}
 * as before; other dimensions save theirs in {@code data/vbparity_ender_dragon_fight.dat}.
 */
public final class DragonFightDimensions {
    public static final String FIELD = "has_ender_dragon_fight";
    private static final Map<DimensionType, Boolean> EXPLICIT = new MapMaker().weakKeys().makeMap();

    private DragonFightDimensions() {
    }

    /** The field's value if the dimension type set it, else null. */
    @Nullable
    public static Boolean explicit(DimensionType type) {
        return EXPLICIT.get(type);
    }

    /** Whether a level of this dimension and type runs a dragon fight. */
    public static boolean hasFight(ResourceKey<Level> dimension, Holder<DimensionType> type) {
        Boolean explicit = explicit(type.value());
        if (explicit != null) {
            return explicit;
        }
        return dimension == Level.END && type.is(BuiltinDimensionTypes.END);
    }

    /** The level's rule with the switch: the dimension-type field when on, the 1.21.1 rule when off. */
    public static boolean shouldHaveFight(ResourceKey<Level> dimension, Holder<DimensionType> type, boolean nativeRule) {
        return nativeRule ? hasFight(dimension, type) : dimension == Level.END && type.is(BuiltinDimensionTypes.END);
    }

    public static Codec<DimensionType> wrap(Codec<DimensionType> base) {
        return new Codec<>() {
            @Override
            public <T> DataResult<Pair<DimensionType, T>> decode(DynamicOps<T> ops, T input) {
                return base.decode(ops, input).map(pair -> {
                    ops.getMap(input).result().ifPresent(map -> {
                        T value = map.get(FIELD);
                        if (value != null) {
                            Codec.BOOL.parse(ops, value).result().ifPresent(b -> EXPLICIT.put(pair.getFirst(), b));
                        }
                    });
                    return pair;
                });
            }

            @Override
            public <T> DataResult<T> encode(DimensionType input, DynamicOps<T> ops, T prefix) {
                DataResult<T> encoded = base.encode(input, ops, prefix);
                Boolean explicit = EXPLICIT.get(input);
                if (explicit == null) {
                    return encoded;
                }
                return encoded.flatMap(map -> ops.mergeToMap(map, ops.createString(FIELD), ops.createBoolean(explicit)));
            }

            @Override
            public String toString() {
                return base + "[has_ender_dragon_fight]";
            }
        };
    }

    /** The saved fight of a level other than the End. */
    public static final class Data extends SavedData {
        public static final String NAME = "vbparity_ender_dragon_fight";
        private final EndDragonFight.Data loaded;
        private EndDragonFight fight;

        private Data(EndDragonFight.Data loaded) {
            this.loaded = loaded;
        }

        public static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(() -> new Data(EndDragonFight.Data.DEFAULT),
                (tag, registries) -> new Data(tag.contains("DragonFight")
                    ? EndDragonFight.Data.CODEC.parse(NbtOps.INSTANCE, tag.get("DragonFight")).result().orElse(EndDragonFight.Data.DEFAULT)
                    : EndDragonFight.Data.DEFAULT)), NAME);
        }

        public EndDragonFight.Data loaded() {
            return this.loaded;
        }

        public void attach(EndDragonFight fight) {
            this.fight = fight;
        }

        @Override
        public boolean isDirty() {
            return this.fight != null;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            EndDragonFight.Data data = this.fight != null ? this.fight.saveData() : this.loaded;
            EndDragonFight.Data.CODEC.encodeStart(NbtOps.INSTANCE, data).result().ifPresent(t -> tag.put("DragonFight", t));
            return tag;
        }
    }
}
