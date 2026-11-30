package com.coolfreeze23.vbparity.systems.entity;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.mixin.FurnaceDurationAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-32. The current game's entity and block-entity NBT keys.
 * <p>
 * <b>Load</b> ({@code Entity.load}, {@code BlockEntity.loadWithComponents/loadCustomOnly}): every native key in the tag is
 * translated to the 1.21.1 key the engine reads (a reverse data fixer), so {@code summon zombie ~ ~ ~ {equipment:{...}}},
 * {@code data merge entity @s {fall_distance:0d}} and native-format NBT work.
 * <p>
 * <b>Save</b> ({@code Entity.saveWithoutId}, {@code BlockEntity.saveWithoutMetadata/saveCustomOnly}): the native keys are
 * written next to the 1.21.1 ones, so {@code data get}, {@code execute if data} and {@code nbt=} selectors see the native
 * keys too, and a world opened without the add-on still reads the 1.21.1 keys.
 * <p>
 * <b>Precedence</b> when a tag has both: if the native value is what the 1.21.1 value would write, nothing changes. If not,
 * one of them was edited: when the native value is still the one this entity last saved, the 1.21.1 key was edited and
 * wins; otherwise the native key wins (native-format input, or a {@code data merge} of a native key).
 */
public final class NativeNbtKeys {
    private static final float DEFAULT_DROP_CHANCE = 0.085F;
    private static final String[] HAND = {"mainhand", "offhand"};
    private static final String[] ARMOR = {"feet", "legs", "chest", "head"};

    private NativeNbtKeys() {
    }

    /** One native ↔ 1.21.1 key mapping. */
    private record Mapping<T>(Class<T> owner, Predicate<T> applies, String[] nativeKeys, String[] legacyKeys,
                              Converter<T> toLegacy, Converter<T> toNative, boolean keepLegacy) {
        Mapping(Class<T> owner, Predicate<T> applies, String[] nativeKeys, String[] legacyKeys, Converter<T> toLegacy, Converter<T> toNative) {
            this(owner, applies, nativeKeys, legacyKeys, toLegacy, toNative, false);
        }
    }

    @FunctionalInterface
    private interface Converter<T> {
        /** Reads one key family from {@code tag} and writes the other into the same tag. */
        void convert(CompoundTag tag, T owner);
    }

    private static final List<Mapping<?>> ENTITY = new ArrayList<>();
    private static final List<Mapping<?>> BLOCK_ENTITY = new ArrayList<>();

    private static <T> void entity(Class<T> owner, Predicate<T> applies, String[] nativeKeys, String[] legacyKeys, Converter<T> toLegacy,
                                   Converter<T> toNative) {
        ENTITY.add(new Mapping<>(owner, applies, nativeKeys, legacyKeys, toLegacy, toNative));
    }

    /** A mapping whose legacy key holds more than the native key (toLegacy edits it in place instead of replacing it). */
    private static <T> void entityMerge(Class<T> owner, Predicate<T> applies, String[] nativeKeys, String[] legacyKeys, Converter<T> toLegacy,
                                        Converter<T> toNative) {
        ENTITY.add(new Mapping<>(owner, applies, nativeKeys, legacyKeys, toLegacy, toNative, true));
    }

    private static String[] keys(String... k) {
        return k;
    }

    static {
        // Entity: FallDistance (float) -> fall_distance (double)
        entity(Entity.class, e -> true, keys("fall_distance"), keys("FallDistance"),
            (t, e) -> t.putFloat("FallDistance", (float) t.getDouble("fall_distance")),
            (t, e) -> {
                if (t.contains("FallDistance", Tag.TAG_ANY_NUMERIC)) {
                    t.putDouble("fall_distance", t.getFloat("FallDistance"));
                }
            });
        // LivingEntity: SleepingX/Y/Z -> sleeping_pos
        entity(LivingEntity.class, e -> true, keys("sleeping_pos"), keys("SleepingX", "SleepingY", "SleepingZ"),
            (t, e) -> {
                BlockPos pos = readPos(t.get("sleeping_pos"));
                if (pos != null) {
                    putXyz(t, "SleepingX", "SleepingY", "SleepingZ", pos);
                }
            },
            (t, e) -> {
                if (t.contains("SleepingX", Tag.TAG_ANY_NUMERIC)) {
                    t.put("sleeping_pos", posTag(t.getInt("SleepingX"), t.getInt("SleepingY"), t.getInt("SleepingZ")));
                }
            });
        // LivingEntity: HurtByTimestamp -> ticks_since_last_hurt_by_mob (native: timestamp = tickCount - ticks; a loaded entity starts at 0)
        entity(LivingEntity.class, e -> true, keys("ticks_since_last_hurt_by_mob"), keys("HurtByTimestamp"),
            (t, e) -> t.putInt("HurtByTimestamp", -t.getInt("ticks_since_last_hurt_by_mob")),
            (t, e) -> {
            });
        // Mob / ArmorStand / horses / saddled mobs: hand, armour, body and saddle items -> equipment
        entity(LivingEntity.class, NativeNbtKeys::hasLegacyEquipment, keys("equipment"),
            keys("HandItems", "ArmorItems", "body_armor_item", "SaddleItem", "Saddle"),
            NativeNbtKeys::equipmentToLegacy, NativeNbtKeys::equipmentToNative);
        // Mob: HandDropChances / ArmorDropChances / body_armor_drop_chance -> drop_chances
        entity(Mob.class, m -> true, keys("drop_chances"), keys("HandDropChances", "ArmorDropChances", "body_armor_drop_chance"),
            NativeNbtKeys::dropChancesToLegacy, NativeNbtKeys::dropChancesToNative);
        // Mob: home_pos / home_radius (native saved home; 1.21.1 never saves its restriction)
        entity(Mob.class, m -> !(m instanceof Turtle) && !isVbCreaking(m), keys("home_pos", "home_radius"), keys(),
            (t, m) -> {
            },
            (t, m) -> {
                if (m.hasRestriction() && m.getRestrictRadius() >= 0) {
                    t.putInt("home_radius", (int) m.getRestrictRadius());
                    t.put("home_pos", posTag(m.getRestrictCenter()));
                }
            });
        // Player: armour and offhand slots of Inventory (100-103, 150) -> equipment (native LivingEntity.equipment; v-sweep)
        entityMerge(Player.class, p -> true, keys("equipment"), keys("Inventory"),
            NativeNbtKeys::playerEquipmentToLegacy, NativeNbtKeys::playerEquipmentToNative);
        // ServerPlayer: Spawn* -> respawn
        entity(ServerPlayer.class, p -> true, keys("respawn"),
            keys("SpawnX", "SpawnY", "SpawnZ", "SpawnAngle", "SpawnPitch", "SpawnDimension", "SpawnForced"),
            NativeNbtKeys::respawnToLegacy, NativeNbtKeys::respawnToNative);
        // ServerPlayer: enteredNetherPosition {x,y,z} -> entered_nether_pos [x,y,z]
        entity(ServerPlayer.class, p -> true, keys("entered_nether_pos"), keys("enteredNetherPosition"),
            (t, p) -> {
                ListTag list = t.getList("entered_nether_pos", Tag.TAG_DOUBLE);
                if (list.size() == 3) {
                    CompoundTag c = new CompoundTag();
                    c.putDouble("x", list.getDouble(0));
                    c.putDouble("y", list.getDouble(1));
                    c.putDouble("z", list.getDouble(2));
                    t.put("enteredNetherPosition", c);
                }
            },
            (t, p) -> {
                if (t.contains("enteredNetherPosition", Tag.TAG_COMPOUND)) {
                    CompoundTag c = t.getCompound("enteredNetherPosition");
                    t.put("entered_nether_pos", doubles(c.getDouble("x"), c.getDouble("y"), c.getDouble("z")));
                }
            });
        // Player: current_explosion_impact_pos -> last_explosion_impact_pos (same format)
        entity(Player.class, p -> true, keys("last_explosion_impact_pos"), keys("current_explosion_impact_pos"),
            (t, p) -> t.put("current_explosion_impact_pos", t.get("last_explosion_impact_pos").copy()),
            (t, p) -> {
                if (t.contains("current_explosion_impact_pos")) {
                    t.put("last_explosion_impact_pos", t.get("current_explosion_impact_pos").copy());
                }
            });
        // Item frames, paintings, leash knots: TileX/Y/Z -> block_pos
        entity(BlockAttachedEntity.class, e -> true, keys("block_pos"), keys("TileX", "TileY", "TileZ"),
            (t, e) -> {
                BlockPos pos = readPos(t.get("block_pos"));
                if (pos != null) {
                    putXyz(t, "TileX", "TileY", "TileZ", pos);
                }
            },
            (t, e) -> {
                if (t.contains("TileX", Tag.TAG_ANY_NUMERIC)) {
                    t.put("block_pos", posTag(t.getInt("TileX"), t.getInt("TileY"), t.getInt("TileZ")));
                }
            });
        // Phantom: AX/AY/AZ, Size -> anchor_pos, size
        entity(Phantom.class, e -> true, keys("anchor_pos", "size"), keys("AX", "AY", "AZ", "Size"),
            (t, e) -> {
                BlockPos pos = readPos(t.get("anchor_pos"));
                if (pos != null) {
                    putXyz(t, "AX", "AY", "AZ", pos);
                }
                if (t.contains("size", Tag.TAG_ANY_NUMERIC)) {
                    t.putInt("Size", t.getInt("size"));
                }
            },
            (t, e) -> {
                if (t.contains("AX", Tag.TAG_ANY_NUMERIC)) {
                    t.put("anchor_pos", posTag(t.getInt("AX"), t.getInt("AY"), t.getInt("AZ")));
                }
                if (t.contains("Size", Tag.TAG_ANY_NUMERIC)) {
                    t.putInt("size", t.getInt("Size"));
                }
            });
        // Vex: BoundX/Y/Z, LifeTicks -> bound_pos, life_ticks
        entity(Vex.class, e -> true, keys("bound_pos", "life_ticks"), keys("BoundX", "BoundY", "BoundZ", "LifeTicks"),
            (t, e) -> {
                BlockPos pos = readPos(t.get("bound_pos"));
                if (pos != null) {
                    putXyz(t, "BoundX", "BoundY", "BoundZ", pos);
                }
                if (t.contains("life_ticks", Tag.TAG_ANY_NUMERIC)) {
                    t.putInt("LifeTicks", t.getInt("life_ticks"));
                }
            },
            (t, e) -> {
                if (t.contains("BoundX", Tag.TAG_ANY_NUMERIC)) {
                    t.put("bound_pos", posTag(t.getInt("BoundX"), t.getInt("BoundY"), t.getInt("BoundZ")));
                }
                if (t.contains("LifeTicks", Tag.TAG_ANY_NUMERIC)) {
                    t.putInt("life_ticks", t.getInt("LifeTicks"));
                }
            });
        // Turtle: HomePosX/Y/Z, HasEgg -> home_pos, has_egg (native saves no travel position)
        entity(Turtle.class, e -> true, keys("home_pos", "has_egg"), keys("HomePosX", "HomePosY", "HomePosZ", "HasEgg"),
            (t, e) -> {
                BlockPos pos = readPos(t.get("home_pos"));
                if (pos == null) {
                    pos = e.blockPosition();
                }
                putXyz(t, "HomePosX", "HomePosY", "HomePosZ", pos);
                t.putBoolean("HasEgg", t.getBoolean("has_egg"));
            },
            (t, e) -> {
                if (t.contains("HomePosX", Tag.TAG_ANY_NUMERIC)) {
                    t.put("home_pos", posTag(t.getInt("HomePosX"), t.getInt("HomePosY"), t.getInt("HomePosZ")));
                }
                if (t.contains("HasEgg")) {
                    t.putBoolean("has_egg", t.getBoolean("HasEgg"));
                }
            });
        // AreaEffectCloud: Particle -> custom_particle (native writes it only for a custom particle)
        entity(AreaEffectCloud.class, e -> true, keys("custom_particle"), keys("Particle"),
            (t, e) -> t.put("Particle", t.get("custom_particle").copy()),
            (t, e) -> {
                if (t.contains("Particle", Tag.TAG_COMPOUND) && !"minecraft:entity_effect".equals(t.getCompound("Particle").getString("type"))) {
                    t.put("custom_particle", t.getCompound("Particle").copy());
                }
            });
        // MinecartTNT: TNTFuse -> fuse
        entity(MinecartTNT.class, e -> true, keys("fuse"), keys("TNTFuse"),
            (t, e) -> t.putInt("TNTFuse", t.getInt("fuse")),
            (t, e) -> {
                if (t.contains("TNTFuse", Tag.TAG_ANY_NUMERIC)) {
                    t.putInt("fuse", t.getInt("TNTFuse"));
                }
            });
        // AbstractMinecart: native DisplayState alone means a custom display block (1.21.1 also needs CustomDisplayTile)
        entity(AbstractMinecart.class, e -> true, keys("DisplayState"), keys("CustomDisplayTile"),
            (t, e) -> {
                t.putBoolean("CustomDisplayTile", true);
                if (!t.contains("DisplayOffset", Tag.TAG_ANY_NUMERIC)) {
                    t.putInt("DisplayOffset", e.getDefaultDisplayOffset());
                }
            },
            (t, e) -> {
            });

        // Containers and beacons: Lock (item name) -> lock (item predicate; name-only predicates map to Lock)
        BLOCK_ENTITY.add(new Mapping<>(BlockEntity.class, be -> be instanceof BaseContainerBlockEntity || be instanceof BeaconBlockEntity,
            keys("lock"), keys("Lock"),
            (t, be) -> {
                String name = NativeLocks.nameOnly(t.getCompound("lock"));
                if (name != null && !name.isEmpty()) {
                    t.putString("Lock", name);
                }
            },
            (t, be) -> {
                if (t.contains("Lock", Tag.TAG_STRING) && !t.getString("Lock").isEmpty()) {
                    t.put("lock", NativeLocks.nameLock(t.getString("Lock")));
                }
            }));
        // Furnaces: BurnTime, CookTime, CookTimeTotal -> lit_time_remaining, cooking_time_spent, cooking_total_time (+ lit_total_time)
        BLOCK_ENTITY.add(new Mapping<>(AbstractFurnaceBlockEntity.class, f -> true,
            keys("lit_time_remaining", "cooking_time_spent", "cooking_total_time", "lit_total_time"), keys("BurnTime", "CookTime", "CookTimeTotal"),
            (t, f) -> {
                t.putInt("BurnTime", t.getShort("lit_time_remaining"));
                t.putInt("CookTime", t.getShort("cooking_time_spent"));
                t.putInt("CookTimeTotal", t.getShort("cooking_total_time"));
            },
            (t, f) -> {
                if (t.contains("BurnTime", Tag.TAG_ANY_NUMERIC)) {
                    t.putShort("lit_time_remaining", (short) t.getInt("BurnTime"));
                    t.putShort("cooking_time_spent", (short) t.getInt("CookTime"));
                    t.putShort("cooking_total_time", (short) t.getInt("CookTimeTotal"));
                    t.putShort("lit_total_time", (short) ((FurnaceDurationAccessor) f).vbp$litDuration());
                }
            }));
    }

    // ---------------------------------------------------------------- entry points

    /** {@code Entity.load} HEAD: the tag the engine should read (the input when nothing changes). */
    public static CompoundTag fixEntity(Entity entity, CompoundTag tag) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get()) {
            return tag;
        }
        return fix(ENTITY, entity, tag, ((NativeNbtHolder) entity).vbp$nativeSnapshot());
    }

    /** {@code Entity.saveWithoutId} TAIL: adds the native keys and remembers them. */
    public static void mirrorEntity(Entity entity, CompoundTag tag) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get()) {
            return;
        }
        ((NativeNbtHolder) entity).vbp$setNativeSnapshot(mirror(ENTITY, entity, tag));
    }

    public static CompoundTag fixBlockEntity(BlockEntity be, CompoundTag tag) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get()) {
            return tag;
        }
        return fix(BLOCK_ENTITY, be, tag, ((NativeNbtHolder) be).vbp$nativeSnapshot());
    }

    public static void mirrorBlockEntity(BlockEntity be, CompoundTag tag) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get()) {
            return;
        }
        ((NativeNbtHolder) be).vbp$setNativeSnapshot(mirror(BLOCK_ENTITY, be, tag));
    }

    /** {@code Entity.load} TAIL: native values with no 1.21.1 key (Mob home, furnace lit total). */
    public static void afterEntityLoad(Entity entity, CompoundTag tag) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get()) {
            return;
        }
        if (entity instanceof Mob mob && !(mob instanceof Turtle) && !isVbCreaking(mob) && tag.contains("home_pos")) {
            BlockPos pos = readPos(tag.get("home_pos"));
            int radius = tag.contains("home_radius", Tag.TAG_ANY_NUMERIC) ? tag.getInt("home_radius") : -1;
            if (pos != null && radius >= 0) {
                mob.restrictTo(pos, radius);
            }
        }
    }

    public static void afterBlockEntityLoad(BlockEntity be, CompoundTag tag) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get()) {
            return;
        }
        if (be instanceof AbstractFurnaceBlockEntity furnace && tag.contains("lit_total_time", Tag.TAG_ANY_NUMERIC)) {
            ((FurnaceDurationAccessor) furnace).vbp$setLitDuration(tag.getShort("lit_total_time"));
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static CompoundTag fix(List<Mapping<?>> mappings, Object owner, CompoundTag in, @Nullable CompoundTag snapshot) {
        CompoundTag out = in;
        for (Mapping m : mappings) {
            if (!m.owner().isInstance(owner) || !m.applies().test(owner) || !hasAny(in, m.nativeKeys())) {
                continue;
            }
            if (m.legacyKeys().length == 0) {
                continue;
            }
            CompoundTag nativePart = part(in, m.nativeKeys());
            if (hasAny(in, m.legacyKeys())) {
                CompoundTag derived = part(in, m.legacyKeys());
                m.toNative().convert(derived, owner);
                if (part(derived, m.nativeKeys()).equals(nativePart)) {
                    continue;
                }
                if (snapshot != null && part(snapshot, m.nativeKeys()).equals(nativePart)) {
                    continue;
                }
            }
            if (out == in) {
                out = in.copy();
            }
            if (!m.keepLegacy()) {
                for (String k : m.legacyKeys()) {
                    out.remove(k);
                }
            }
            m.toLegacy().convert(out, owner);
        }
        return out;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static CompoundTag mirror(List<Mapping<?>> mappings, Object owner, CompoundTag tag) {
        CompoundTag snapshot = new CompoundTag();
        for (Mapping m : mappings) {
            if (!m.owner().isInstance(owner) || !m.applies().test(owner)) {
                continue;
            }
            m.toNative().convert(tag, owner);
            for (String k : m.nativeKeys()) {
                Tag v = tag.get(k);
                if (v != null) {
                    snapshot.put(k, v.copy());
                }
            }
        }
        return snapshot;
    }

    private static boolean hasAny(CompoundTag tag, String[] keys) {
        for (String k : keys) {
            if (tag.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private static CompoundTag part(CompoundTag tag, String[] keys) {
        CompoundTag out = new CompoundTag();
        for (String k : keys) {
            Tag v = tag.get(k);
            if (v != null) {
                out.put(k, v.copy());
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- equipment

    private static boolean isSaddleable(LivingEntity e) {
        return e instanceof Pig || e instanceof Strider;
    }

    private static boolean hasLegacyEquipment(LivingEntity e) {
        return e instanceof Mob || e instanceof ArmorStand;
    }

    private static void equipmentToLegacy(CompoundTag t, LivingEntity e) {
        CompoundTag eq = t.getCompound("equipment");
        ListTag hands = new ListTag();
        for (String s : HAND) {
            hands.add(eq.contains(s, Tag.TAG_COMPOUND) ? eq.getCompound(s).copy() : new CompoundTag());
        }
        ListTag armor = new ListTag();
        for (String s : ARMOR) {
            armor.add(eq.contains(s, Tag.TAG_COMPOUND) ? eq.getCompound(s).copy() : new CompoundTag());
        }
        t.put("HandItems", hands);
        t.put("ArmorItems", armor);
        if (e instanceof Mob) {
            if (eq.contains("body", Tag.TAG_COMPOUND)) {
                t.put("body_armor_item", eq.getCompound("body").copy());
                if (!t.contains("body_armor_drop_chance", Tag.TAG_ANY_NUMERIC)) {
                    t.putFloat("body_armor_drop_chance", DEFAULT_DROP_CHANCE);
                }
            }
        }
        if (e instanceof AbstractHorse && eq.contains("saddle", Tag.TAG_COMPOUND)) {
            t.put("SaddleItem", eq.getCompound("saddle").copy());
        }
        if (isSaddleable(e)) {
            t.putBoolean("Saddle", eq.contains("saddle", Tag.TAG_COMPOUND));
        }
    }

    private static void equipmentToNative(CompoundTag t, LivingEntity e) {
        CompoundTag eq = new CompoundTag();
        ListTag hands = t.getList("HandItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < HAND.length && i < hands.size(); i++) {
            putStack(eq, HAND[i], hands.getCompound(i));
        }
        ListTag armor = t.getList("ArmorItems", Tag.TAG_COMPOUND);
        for (int i = 0; i < ARMOR.length && i < armor.size(); i++) {
            putStack(eq, ARMOR[i], armor.getCompound(i));
        }
        if (t.contains("body_armor_item", Tag.TAG_COMPOUND)) {
            putStack(eq, "body", t.getCompound("body_armor_item"));
        }
        if (t.contains("SaddleItem", Tag.TAG_COMPOUND)) {
            putStack(eq, "saddle", t.getCompound("SaddleItem"));
        }
        if (isSaddleable(e) && t.getBoolean("Saddle")) {
            CompoundTag saddle = new CompoundTag();
            saddle.putString("id", "minecraft:saddle");
            saddle.putInt("count", 1);
            eq.put("saddle", saddle);
        }
        if (!eq.isEmpty()) {
            t.put("equipment", eq);
        }
    }

    /** Native player equipment slots and their 1.21.1 Inventory slot numbers (unsigned byte). */
    private static final String[] PLAYER_EQUIPMENT = {"feet", "legs", "chest", "head", "offhand"};
    private static final int[] PLAYER_SLOTS = {100, 101, 102, 103, 150};

    private static void playerEquipmentToLegacy(CompoundTag t, Player p) {
        CompoundTag eq = t.getCompound("equipment");
        ListTag inventory = t.getList("Inventory", Tag.TAG_COMPOUND);
        ListTag out = new ListTag();
        for (int i = 0; i < inventory.size(); i++) {
            CompoundTag entry = inventory.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            boolean equipment = false;
            for (int s : PLAYER_SLOTS) {
                equipment |= s == slot;
            }
            if (!equipment) {
                out.add(entry.copy());
            }
        }
        for (int i = 0; i < PLAYER_EQUIPMENT.length; i++) {
            if (eq.contains(PLAYER_EQUIPMENT[i], Tag.TAG_COMPOUND)) {
                CompoundTag stack = eq.getCompound(PLAYER_EQUIPMENT[i]).copy();
                if (!stack.contains("count", Tag.TAG_ANY_NUMERIC)) {
                    stack.putInt("count", 1);
                }
                stack.putByte("Slot", (byte) PLAYER_SLOTS[i]);
                out.add(stack);
            }
        }
        t.put("Inventory", out);
    }

    private static void playerEquipmentToNative(CompoundTag t, Player p) {
        if (!t.contains("Inventory", Tag.TAG_LIST)) {
            return;
        }
        ListTag inventory = t.getList("Inventory", Tag.TAG_COMPOUND);
        CompoundTag eq = new CompoundTag();
        boolean mainHand = false;
        int selected = t.getInt("SelectedItemSlot");
        for (int i = 0; i < inventory.size(); i++) {
            CompoundTag entry = inventory.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            for (int s = 0; s < PLAYER_SLOTS.length; s++) {
                if (PLAYER_SLOTS[s] == slot) {
                    CompoundTag stack = entry.copy();
                    stack.remove("Slot");
                    putStack(eq, PLAYER_EQUIPMENT[s], stack);
                }
            }
            mainHand |= slot == selected && !entry.getString("id").isEmpty();
        }
        // native writes the map whenever PlayerEquipment is not empty, which includes a held main-hand item
        if (!eq.isEmpty() || mainHand) {
            t.put("equipment", eq);
        }
    }

    private static void putStack(CompoundTag eq, String slot, CompoundTag stack) {
        if (!stack.isEmpty() && stack.contains("id", Tag.TAG_STRING) && !"minecraft:air".equals(stack.getString("id"))) {
            eq.put(slot, stack.copy());
        }
    }

    private static void dropChancesToLegacy(CompoundTag t, Mob m) {
        CompoundTag dc = t.getCompound("drop_chances");
        ListTag hands = new ListTag();
        for (String s : HAND) {
            hands.add(FloatTag.valueOf(chance(dc, s)));
        }
        ListTag armor = new ListTag();
        for (String s : ARMOR) {
            armor.add(FloatTag.valueOf(chance(dc, s)));
        }
        t.put("HandDropChances", hands);
        t.put("ArmorDropChances", armor);
        t.putFloat("body_armor_drop_chance", chance(dc, "body"));
    }

    private static float chance(CompoundTag dc, String slot) {
        return dc.contains(slot, Tag.TAG_ANY_NUMERIC) ? Math.max(0.0F, dc.getFloat(slot)) : DEFAULT_DROP_CHANCE;
    }

    private static void dropChancesToNative(CompoundTag t, Mob m) {
        CompoundTag dc = new CompoundTag();
        ListTag hands = t.getList("HandDropChances", Tag.TAG_FLOAT);
        for (int i = 0; i < HAND.length && i < hands.size(); i++) {
            putChance(dc, HAND[i], hands.getFloat(i));
        }
        ListTag armor = t.getList("ArmorDropChances", Tag.TAG_FLOAT);
        for (int i = 0; i < ARMOR.length && i < armor.size(); i++) {
            putChance(dc, ARMOR[i], armor.getFloat(i));
        }
        if (t.contains("body_armor_drop_chance", Tag.TAG_ANY_NUMERIC)) {
            putChance(dc, "body", t.getFloat("body_armor_drop_chance"));
        }
        if (!dc.isEmpty()) {
            t.put("drop_chances", dc);
        }
    }

    private static void putChance(CompoundTag dc, String slot, float chance) {
        if (chance != DEFAULT_DROP_CHANCE) {
            dc.putFloat(slot, chance);
        }
    }

    // ---------------------------------------------------------------- respawn

    private static void respawnToLegacy(CompoundTag t, ServerPlayer p) {
        CompoundTag r = t.getCompound("respawn");
        BlockPos pos = readPos(r.get("pos"));
        if (pos == null) {
            return;
        }
        putXyz(t, "SpawnX", "SpawnY", "SpawnZ", pos);
        t.putFloat("SpawnAngle", r.getFloat("yaw"));
        t.putFloat("SpawnPitch", r.getFloat("pitch"));
        t.putString("SpawnDimension", r.contains("dimension", Tag.TAG_STRING) ? r.getString("dimension") : "minecraft:overworld");
        t.putBoolean("SpawnForced", r.getBoolean("forced"));
    }

    private static void respawnToNative(CompoundTag t, ServerPlayer p) {
        if (!t.contains("SpawnX", Tag.TAG_ANY_NUMERIC) || !t.contains("SpawnY", Tag.TAG_ANY_NUMERIC) || !t.contains("SpawnZ", Tag.TAG_ANY_NUMERIC)) {
            return;
        }
        CompoundTag r = new CompoundTag();
        r.putString("dimension", t.contains("SpawnDimension", Tag.TAG_STRING) ? t.getString("SpawnDimension") : "minecraft:overworld");
        r.put("pos", posTag(t.getInt("SpawnX"), t.getInt("SpawnY"), t.getInt("SpawnZ")));
        r.putFloat("yaw", t.getFloat("SpawnAngle"));
        r.putFloat("pitch", t.getFloat("SpawnPitch"));
        if (t.getBoolean("SpawnForced")) {
            r.putBoolean("forced", true);
        }
        t.put("respawn", r);
    }

    // ---------------------------------------------------------------- helpers

    private static boolean isVbCreaking(Mob mob) {
        return mob.getClass().getName().startsWith("com.blackgear.vanillabackport.") && mob.getClass().getSimpleName().equals("Creaking");
    }

    /** Native {@code BlockPos.CODEC}: an int array (or int list) of three. */
    @Nullable
    static BlockPos readPos(@Nullable Tag tag) {
        if (tag instanceof IntArrayTag arr && arr.size() == 3) {
            return new BlockPos(arr.get(0).getAsInt(), arr.get(1).getAsInt(), arr.get(2).getAsInt());
        }
        if (tag instanceof ListTag list && list.size() == 3 && list.get(0) instanceof NumericTag) {
            return new BlockPos(((NumericTag) list.get(0)).getAsInt(), ((NumericTag) list.get(1)).getAsInt(), ((NumericTag) list.get(2)).getAsInt());
        }
        return null;
    }

    private static IntArrayTag posTag(int x, int y, int z) {
        return new IntArrayTag(new int[] {x, y, z});
    }

    private static IntArrayTag posTag(BlockPos pos) {
        return posTag(pos.getX(), pos.getY(), pos.getZ());
    }

    private static void putXyz(CompoundTag t, String x, String y, String z, BlockPos pos) {
        t.putInt(x, pos.getX());
        t.putInt(y, pos.getY());
        t.putInt(z, pos.getZ());
    }

    private static ListTag doubles(double... values) {
        ListTag list = new ListTag();
        for (double v : values) {
            list.add(DoubleTag.valueOf(v));
        }
        return list;
    }

    /** Duck interface on Entity and BlockEntity: the native keys last written, for the precedence rule. */
    public interface NativeNbtHolder {
        @Nullable
        CompoundTag vbp$nativeSnapshot();

        void vbp$setNativeSnapshot(@Nullable CompoundTag snapshot);
    }
}
