package com.coolfreeze23.vbparity.sweep.sys;

import com.blackgear.vanillabackport.common.level.worldgen.features.SpeleothemClusterConfiguration;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.sweep.sys.mixin.ConduitInvoker;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.GameEventTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.state.properties.StructureMode;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** v-sweep systems: SYS-32 new-system keys, the boat type compatibility, VP-UI14 details, speleothem codec, bounce, sensor ranges. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SweepSysGameTests {
    private static final String T = "mayhem_small";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R with(ModConfigSpec.BooleanValue sw, boolean on, Supplier<R> body) {
        boolean previous = sw.get();
        sw.set(on);
        try {
            return body.get();
        } finally {
            sw.set(previous);
        }
    }

    private static CompoundTag parse(String snbt) {
        try {
            return TagParser.parseTag(snbt);
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("bad snbt " + snbt);
        }
    }

    private static EntityType<?> type(String id) {
        return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(id));
    }

    // ------------------------------------------------------------------ game event capture

    private static final List<Object[]> EVENTS = new ArrayList<>();
    private static volatile boolean listening;
    private static boolean registered;

    private static synchronized void listen() {
        if (!registered) {
            registered = true;
            NeoForge.EVENT_BUS.addListener((VanillaGameEvent e) -> {
                if (listening && !e.getLevel().isClientSide()) {
                    synchronized (EVENTS) {
                        EVENTS.add(new Object[] {e.getVanillaEvent(), e.getEventPosition(), e.getCause()});
                    }
                }
            });
        }
        synchronized (EVENTS) {
            EVENTS.clear();
        }
        listening = true;
    }

    private static List<Object[]> events(Holder<GameEvent> event, Entity cause) {
        List<Object[]> out = new ArrayList<>();
        synchronized (EVENTS) {
            for (Object[] e : EVENTS) {
                @SuppressWarnings("unchecked")
                Holder<GameEvent> h = (Holder<GameEvent>) e[0];
                if (h.is(event.unwrapKey().orElseThrow()) && (cause == null || e[2] == cause)) {
                    out.add(e);
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ VillagerDataFinalized

    @GameTest(template = T)
    public static void sweep_sys_villager_data_finalized(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        VillagerType biomeType = VillagerType.byBiome(level.getBiome(at));
        VillagerType other = biomeType == VillagerType.DESERT ? VillagerType.SNOW : VillagerType.DESERT;
        // a fresh villager spawned for any reason takes its biome's type (1.21.1: only command/egg/spawner/dispenser)
        Villager fresh = EntityType.VILLAGER.create(level);
        fresh.moveTo(Vec3.atBottomCenterOf(at));
        fresh.setVillagerData(fresh.getVillagerData().setType(other));
        fresh.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
        check(fresh.getVillagerData().getType() == biomeType, "natural spawn type " + fresh.getVillagerData().getType() + ", want " + biomeType);
        // a villager loaded with villager data keeps it even through a command spawn (1.21.1 retyped it)
        CompoundTag tag = parse("{id:\"minecraft:villager\",VillagerData:{type:\"minecraft:" + BuiltInRegistries.VILLAGER_TYPE.getKey(other).getPath()
            + "\",profession:\"minecraft:none\",level:1}}");
        Villager loaded = (Villager) EntityType.loadEntityRecursive(tag, level, e -> e);
        check(loaded != null, "no villager");
        loaded.moveTo(Vec3.atBottomCenterOf(at));
        loaded.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.COMMAND, null);
        check(loaded.getVillagerData().getType() == other, "loaded villager retyped to " + loaded.getVillagerData().getType());
        check(loaded.saveWithoutId(new CompoundTag()).getBoolean("VillagerDataFinalized"), "VillagerDataFinalized not saved");
        // switch off: 1.21.1 (natural spawn keeps the given type, command spawn retypes)
        with(ParityConfig.NATIVE_VILLAGER_TYPE_FINALIZE, false, () -> {
            Villager off = EntityType.VILLAGER.create(level);
            off.moveTo(Vec3.atBottomCenterOf(at));
            off.setVillagerData(off.getVillagerData().setType(other));
            off.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.NATURAL, null);
            check(off.getVillagerData().getType() == other, "switch off: natural spawn retyped");
            Villager offLoaded = (Villager) EntityType.loadEntityRecursive(tag, level, e -> e);
            offLoaded.moveTo(Vec3.atBottomCenterOf(at));
            offLoaded.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.COMMAND, null);
            check(offLoaded.getVillagerData().getType() == biomeType, "switch off: command spawn kept the type");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ last_hurt_by_mob

    @GameTest(template = T)
    public static void sweep_sys_hurt_by_mob_memory(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        Zombie attacker = helper.spawn(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        victim.setNoAi(true);
        attacker.setNoAi(true);
        victim.setLastHurtByMob(attacker);
        CompoundTag saved = victim.saveWithoutId(new CompoundTag());
        check(saved.hasUUID("last_hurt_by_mob") && saved.getUUID("last_hurt_by_mob").equals(attacker.getUUID()), "last_hurt_by_mob not saved: " + saved);
        check(saved.contains("ticks_since_last_hurt_by_mob"), "ticks_since_last_hurt_by_mob not saved");
        // a reloaded copy remembers its attacker (resolved by UUID)
        Zombie copy = EntityType.ZOMBIE.create(level);
        copy.load(saved);
        check(copy.getLastHurtByMob() == attacker, "reloaded attacker " + copy.getLastHurtByMob());
        check(copy.getKillCredit() == attacker, "kill credit " + copy.getKillCredit());
        // an unresolved reference survives a save
        Zombie lost = EntityType.ZOMBIE.create(level);
        CompoundTag ghost = saved.copy();
        UUID missing = UUID.randomUUID();
        ghost.putUUID("last_hurt_by_mob", missing);
        lost.load(ghost);
        check(lost.getLastHurtByMob() == null, "missing attacker resolved");
        check(missing.equals(lost.saveWithoutId(new CompoundTag()).getUUID("last_hurt_by_mob")), "unresolved reference not kept");
        with(ParityConfig.NATIVE_HURT_BY_MOB_MEMORY, false, () -> {
            Zombie off = EntityType.ZOMBIE.create(level);
            off.load(saved);
            check(off.getLastHurtByMob() == null, "switch off: attacker remembered");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ conduit Target

    @GameTest(template = T)
    public static void sweep_sys_conduit_target(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rel = new BlockPos(3, 2, 3);
        helper.setBlock(rel, Blocks.CONDUIT);
        BlockPos pos = helper.absolutePos(rel);
        ConduitBlockEntity be = (ConduitBlockEntity) level.getBlockEntity(pos);
        List<BlockPos> frame = new ArrayList<>();
        for (int i = 0; i < 42; i++) {
            frame.add(pos.above(100 + i));
        }
        // a target inside the 8-block box but 9.9 blocks away: native drops it, 1.21.1 attacked it
        Zombie far = EntityType.ZOMBIE.create(level);
        far.moveTo(pos.getX() + 7.5, pos.getY(), pos.getZ() + 7.5);
        far.setNoAi(true);
        level.addFreshEntity(far);
        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
        tag.putUUID("Target", far.getUUID());
        be.loadWithComponents(tag, level.registryAccess());
        float health = far.getHealth();
        ConduitInvoker.vbp$updateDestroyTarget(level, pos, level.getBlockState(pos), frame, be);
        check(far.getHealth() == health, "out-of-range loaded target was attacked");
        // an unresolved reference is saved
        UUID missing = UUID.randomUUID();
        CompoundTag t2 = be.saveWithoutMetadata(level.registryAccess());
        t2.putUUID("Target", missing);
        be.loadWithComponents(t2, level.registryAccess());
        CompoundTag after = be.saveWithoutMetadata(level.registryAccess());
        check(after.hasUUID("Target") && after.getUUID("Target").equals(missing), "unresolved target not saved: " + after);
        with(ParityConfig.NATIVE_CONDUIT_TARGET, false, () -> {
            CompoundTag t3 = be.saveWithoutMetadata(level.registryAccess());
            t3.putUUID("Target", far.getUUID());
            be.loadWithComponents(t3, level.registryAccess());
            ConduitInvoker.vbp$updateDestroyTarget(level, pos, level.getBlockState(pos), frame, be);
            check(far.getHealth() < health, "switch off: 1.21.1 attacks the loaded target");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ structure block strict

    @GameTest(template = T)
    public static void sweep_sys_structure_block_strict(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("vbparity", "sweep_lone_fence");
        BlockPos src = helper.absolutePos(new BlockPos(0, 4, 0));
        level.setBlock(src, Blocks.OAK_FENCE.defaultBlockState(), 2);
        StructureTemplate template = level.getStructureManager().getOrCreate(id);
        template.fillFromWorld(level, src, new net.minecraft.core.Vec3i(1, 1, 1), false, null);
        level.setBlock(src, Blocks.AIR.defaultBlockState(), 2);
        boolean strict = placeFence(helper, id, new BlockPos(1, 2, 1), true);
        boolean loose = placeFence(helper, id, new BlockPos(4, 2, 4), false);
        check(!strict, "strict placement updated the fence's shape (connected east)");
        check(loose, "non-strict placement did not connect the fence");
        // the flag is saved
        BlockPos sbRel = new BlockPos(1, 1, 5);
        helper.setBlock(sbRel, Blocks.STRUCTURE_BLOCK);
        StructureBlockEntity sb = (StructureBlockEntity) level.getBlockEntity(helper.absolutePos(sbRel));
        CompoundTag tag = sb.saveWithoutMetadata(level.registryAccess());
        tag.putBoolean("strict", true);
        sb.loadWithComponents(tag, level.registryAccess());
        check(sb.saveWithoutMetadata(level.registryAccess()).getBoolean("strict"), "strict not saved");
        boolean off = with(ParityConfig.NATIVE_STRUCTURE_BLOCK_STRICT, false, () -> placeFence(helper, id, new BlockPos(1, 2, 4), true));
        check(off, "switch off: strict ignored, the fence connects");
        helper.succeed();
    }

    /** Places the lone-fence template with a structure block next to a stone block on its east; true when it connected. */
    private static boolean placeFence(GameTestHelper helper, ResourceLocation id, BlockPos rel, boolean strict) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(rel.east(), Blocks.STONE);
        BlockPos sbRel = rel.below();
        helper.setBlock(sbRel, Blocks.STRUCTURE_BLOCK);
        StructureBlockEntity sb = (StructureBlockEntity) level.getBlockEntity(helper.absolutePos(sbRel));
        sb.setStructureName(id);
        sb.setMode(StructureMode.LOAD);
        sb.setStructurePos(new BlockPos(0, 1, 0));
        CompoundTag tag = sb.saveWithoutMetadata(level.registryAccess());
        tag.putBoolean("strict", strict);
        sb.loadWithComponents(tag, level.registryAccess());
        sb.placeStructure(level);
        return level.getBlockState(helper.absolutePos(rel)).getValue(FenceBlock.EAST);
    }

    // ------------------------------------------------------------------ trial spawner registry configs

    @GameTest(template = T)
    public static void sweep_sys_trial_spawner_configs(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int entries = level.registryAccess().registry(TrialSpawnerConfigs.REGISTRY).map(r -> r.size()).orElse(-1);
        check(entries == 28, "trial_spawner registry has " + entries + " entries");
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, Blocks.TRIAL_SPAWNER);
        TrialSpawnerBlockEntity be = (TrialSpawnerBlockEntity) level.getBlockEntity(helper.absolutePos(rel));
        // by id: the registry entries, ominous without 1.21.1's merge (breeze ominous simultaneous_mobs is the default 2)
        CompoundTag byId = be.saveWithoutMetadata(level.registryAccess());
        byId.putString("normal_config", "minecraft:trial_chamber/breeze/normal");
        byId.putString("ominous_config", "minecraft:trial_chamber/breeze/ominous");
        be.loadWithComponents(byId.copy(), level.registryAccess());
        TrialSpawner spawner = be.getTrialSpawner();
        check(spawner.getNormalConfig().simultaneousMobs() == 1.0F && spawner.getNormalConfig().ticksBetweenSpawn() == 20, "normal by id");
        check(spawner.getOminousConfig().simultaneousMobs() == 2.0F && spawner.getOminousConfig().totalMobs() == 4.0F, "ominous by id "
            + spawner.getOminousConfig().simultaneousMobs());
        CompoundTag saved = be.saveWithoutMetadata(level.registryAccess());
        check(saved.getCompound(TrialSpawnerConfigs.IDS_KEY).getString("ominous").equals("minecraft:trial_chamber/breeze/ominous"), "ids not saved");
        check(saved.get("normal_config") instanceof CompoundTag, "inline normal config not kept for 1.21.1");
        // a 1.21.1 save of a vanilla breeze chamber spawner (ominous delta, defaults omitted): native maps it to the registry
        CompoundTag legacy = be.saveWithoutMetadata(level.registryAccess());
        legacy.remove(TrialSpawnerConfigs.IDS_KEY);
        legacy.put("normal_config", parse("{simultaneous_mobs: 1.0f, simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:breeze\"}}, weight: 1}], ticks_between_spawn: 20, total_mobs: 2.0f, total_mobs_added_per_player: 1.0f}"));
        legacy.put("ominous_config", parse("{loot_tables_to_eject: [{data: \"minecraft:spawners/ominous/trial_chamber/key\", weight: 3}, {data: \"minecraft:spawners/ominous/trial_chamber/consumables\", weight: 7}], simultaneous_mobs_added_per_player: 0.5f, spawn_potentials: [{data: {entity: {id: \"minecraft:breeze\"}}, weight: 1}], ticks_between_spawn: 20, total_mobs: 4.0f, total_mobs_added_per_player: 1.0f}"));
        be.loadWithComponents(legacy.copy(), level.registryAccess());
        check(be.getTrialSpawner().getOminousConfig().simultaneousMobs() == 2.0F,
            "reloaded vanilla ominous breeze spawner has simultaneous_mobs " + be.getTrialSpawner().getOminousConfig().simultaneousMobs());
        // switch off (fresh spawners): ids are not understood (1.21.1 keeps the defaults), and the merge is back
        with(ParityConfig.NATIVE_TRIAL_SPAWNER_CONFIGS, false, () -> {
            helper.setBlock(new BlockPos(4, 2, 2), Blocks.TRIAL_SPAWNER);
            TrialSpawnerBlockEntity off = (TrialSpawnerBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(4, 2, 2)));
            off.loadWithComponents(byId.copy(), level.registryAccess());
            check(off.getTrialSpawner().getNormalConfig().simultaneousMobs() != 1.0F, "switch off: id resolved");
            helper.setBlock(new BlockPos(4, 2, 4), Blocks.TRIAL_SPAWNER);
            TrialSpawnerBlockEntity off2 = (TrialSpawnerBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(4, 2, 4)));
            off2.loadWithComponents(legacy.copy(), level.registryAccess());
            check(off2.getTrialSpawner().getOminousConfig().simultaneousMobs() == 1.0F, "switch off: 1.21.1 merge expected");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ boat type compatibility

    @GameTest(template = T)
    public static void sweep_sys_boat_type_compat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        Boat boat = new Boat(level, at.x, at.y, at.z);
        boat.setVariant(Boat.Type.BIRCH);
        level.addFreshEntity(boat);
        check(boat.getType() == type("birch_boat"), "not split: " + boat.getType());
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
        check(level.getEntities(EntityType.BOAT, box, e -> true).contains(boat), "getEntities(EntityType.BOAT) misses the birch boat");
        check(level.getEntities(EntityType.CHEST_BOAT, box, e -> true).isEmpty(), "chest boat lookup found a plain boat");
        check(EntityTypePredicate.of(EntityType.BOAT).matches(boat.getType()), "predicate type=boat misses birch_boat");
        check(!EntityTypePredicate.of(EntityType.CHEST_BOAT).matches(boat.getType()), "predicate chest_boat matches birch_boat");
        check(EntityTypePredicate.of(type("birch_boat")).matches(boat.getType()), "native predicate");
        Entity potion = type("splash_potion").create(level);
        check(EntityType.POTION.tryCast(potion) == potion, "EntityType.POTION misses splash_potion");
        with(ParityConfig.NATIVE_BOAT_TYPE_COMPAT, false, () -> {
            check(level.getEntities(EntityType.BOAT, box, e -> true).isEmpty(), "switch off: old type still finds native boats");
            check(!EntityTypePredicate.of(EntityType.BOAT).matches(boat.getType()), "switch off: predicate");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ VP-UI14 spawn egg and item components

    @GameTest(template = T)
    public static void sweep_sys_spawn_egg_details(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "vbp_sweep_egg"));
        CompoundTag data = parse("{sweep:7}");
        // baby from an egg used on a cow: the egg's custom_data is the baby's data compound
        Cow parent = helper.spawn(EntityType.COW, new BlockPos(1, 2, 1));
        ItemStack egg = new ItemStack(Items.COW_SPAWN_EGG, 2);
        egg.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        SpawnEggItem item = (SpawnEggItem) Items.COW_SPAWN_EGG;
        var baby = item.spawnOffspringFromSpawnEgg(player, parent, EntityType.COW, level, parent.position(), egg);
        check(baby.isPresent(), "no baby");
        check(((EntityCustomData) baby.get()).vbp$customData().getInt("sweep") == 7, "baby data " + ((EntityCustomData) baby.get()).vbp$customData());
        // egg used on a block with a collision shape: entity_place is at the spawn position above it
        BlockPos floor = new BlockPos(5, 1, 5);
        helper.setBlock(floor, Blocks.STONE);
        BlockPos clicked = helper.absolutePos(floor);
        ItemStack egg2 = new ItemStack(Items.COW_SPAWN_EGG);
        egg2.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        player.setItemInHand(InteractionHand.MAIN_HAND, egg2);
        listen();
        try {
            item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clicked), Direction.UP, clicked, false)));
        } finally {
            listening = false;
        }
        List<Object[]> placed = events(GameEvent.ENTITY_PLACE, player);
        check(placed.size() == 1, "entity_place events " + placed.size());
        check(((Vec3) placed.get(0)[1]).equals(Vec3.atCenterOf(clicked.above())), "entity_place at " + placed.get(0)[1] + ", want above " + clicked);
        List<Cow> cows = level.getEntitiesOfClass(Cow.class, new AABB(clicked.above()).inflate(1.5), c -> c != parent && !c.isBaby());
        check(cows.size() == 1 && ((EntityCustomData) cows.get(0)).vbp$customData().getInt("sweep") == 7, "egg-spawned cow has no custom data");
        // item frame from an item with custom_data
        BlockPos wall = new BlockPos(3, 2, 6);
        helper.setBlock(wall, Blocks.STONE);
        BlockPos wallAbs = helper.absolutePos(wall);
        ItemStack frame = new ItemStack(Items.ITEM_FRAME);
        frame.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        player.setItemInHand(InteractionHand.MAIN_HAND, frame);
        Items.ITEM_FRAME.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(wallAbs), Direction.NORTH, wallAbs, false)));
        List<ItemFrame> frames = level.getEntitiesOfClass(ItemFrame.class, new AABB(wallAbs).inflate(1.5));
        check(frames.size() == 1 && ((EntityCustomData) frames.get(0)).vbp$customData().getInt("sweep") == 7, "item frame custom data " + frames.size());
        with(ParityConfig.NATIVE_ITEM_SPAWN_COMPONENTS, false, () -> {
            Cow p2 = helper.spawn(EntityType.COW, new BlockPos(1, 2, 4));
            ItemStack e3 = new ItemStack(Items.COW_SPAWN_EGG);
            e3.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            var b2 = item.spawnOffspringFromSpawnEgg(player, p2, EntityType.COW, level, p2.position(), e3);
            check(b2.isPresent() && ((EntityCustomData) b2.get()).vbp$customData().isEmpty(), "switch off: baby took custom data");
            return null;
        });
        helper.succeed();
    }

    // ------------------------------------------------------------------ speleothem native fields

    @GameTest(template = T)
    public static void sweep_sys_speleothem_native_fields(GameTestHelper helper) {
        String common = "\"base_block\":{\"Name\":\"minecraft:dripstone_block\"},\"density\":{\"type\":\"minecraft:uniform\",\"max_exclusive\":0.7,\"min_inclusive\":0.3},"
            + "\"floor_to_ceiling_search_range\":12,\"height\":{\"type\":\"minecraft:uniform\",\"max_inclusive\":6,\"min_inclusive\":3},\"height_deviation\":3,"
            + "\"max_distance_from_center_affecting_height_bias\":8,\"max_stalagmite_stalactite_height_diff\":1,"
            + "\"pointed_block\":{\"Name\":\"minecraft:pointed_dripstone\"},\"radius\":{\"type\":\"minecraft:uniform\",\"max_inclusive\":8,\"min_inclusive\":2},"
            + "\"replaceable_blocks\":\"#minecraft:dripstone_replaceable_blocks\",\"speleothem_block_layer_thickness\":{\"type\":\"minecraft:uniform\",\"max_inclusive\":4,\"min_inclusive\":2},"
            + "\"wetness\":{\"type\":\"minecraft:clamped_normal\",\"deviation\":0.3,\"max\":0.9,\"mean\":0.1,\"min\":0.1}";
        JsonElement nativeJson = JsonParser.parseString("{" + common + ",\"chance_of_speleothem_at_max_distance_from_center\":0.1,"
            + "\"max_distance_from_edge_affecting_chance_of_speleothem\":3}");
        var decoded = SpeleothemClusterConfiguration.CODEC.parse(JsonOps.INSTANCE, nativeJson);
        check(decoded.result().isPresent(), "native field names do not decode: " + decoded.error().map(e -> e.message()).orElse(""));
        SpeleothemClusterConfiguration config = decoded.result().get();
        check(config.chanceOfSpeleothemColumnAtMaxDistanceFromCenter() == 0.1F && config.maxDistanceFromEdgeAffectingChanceOfSpeleothemColumn() == 3,
            "native values " + config);
        JsonElement vbJson = JsonParser.parseString("{" + common + ",\"chance_of_speleothem_column_at_max_distance_from_center\":0.2,"
            + "\"max_distance_from_edge_affecting_chance_of_speleothem_column\":4}");
        var vb = SpeleothemClusterConfiguration.CODEC.parse(JsonOps.INSTANCE, vbJson).result();
        check(vb.isPresent() && vb.get().chanceOfSpeleothemColumnAtMaxDistanceFromCenter() == 0.2F, "VB names stopped decoding");
        helper.succeed();
    }

    // ------------------------------------------------------------------ minecraft:bounce

    @GameTest(template = T, timeoutTicks = 120)
    public static void sweep_sys_bounce_game_event(GameTestHelper helper) {
        var bounce = BuiltInRegistries.GAME_EVENT.getHolder(BounceGameEvent.KEY);
        check(bounce.isPresent(), "minecraft:bounce not registered");
        check(bounce.get().is(GameEventTags.VIBRATIONS) && bounce.get().is(GameEventTags.WARDEN_CAN_LISTEN), "bounce tags");
        check(!bounce.get().is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING), "bounce ignored while sneaking");
        check(VibrationSystem.getGameEventFrequency(bounce.get()) == 2, "bounce frequency " + VibrationSystem.getGameEventFrequency(bounce.get()));
        check(BounceGameEvent.event().is(BounceGameEvent.KEY), "bounces do not emit minecraft:bounce");
        check(with(ParityConfig.NATIVE_BOUNCE_GAME_EVENT, false, () -> BounceGameEvent.event().is(GameEvent.HIT_GROUND.unwrapKey().orElseThrow())),
            "switch off: hit_ground expected");
        // a zombie dropped on a slime block bounces with minecraft:bounce
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.SLIME_BLOCK);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 5, 3));
        zombie.setNoAi(false);
        listen();
        helper.succeedWhen(() -> {
            if (events(bounce.get(), zombie).isEmpty()) {
                throw new GameTestAssertException("no bounce event yet");
            }
            listening = false;
        });
    }

    // ------------------------------------------------------------------ sensor ranges (native leak)

    @GameTest(template = T)
    public static void sweep_sys_sensor_range_leak(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(3, 3, 3));
        Villager watcher = EntityType.VILLAGER.create(level);
        watcher.moveTo(Vec3.atBottomCenterOf(base));
        watcher.setNoAi(true);
        level.addFreshEntity(watcher);
        watcher.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40.0);
        Zombie body = EntityType.ZOMBIE.create(level);
        body.moveTo(Vec3.atBottomCenterOf(base.above(2)));
        body.setNoAi(true);
        level.addFreshEntity(body);
        Villager target = EntityType.VILLAGER.create(level);
        target.moveTo(Vec3.atBottomCenterOf(base.above(2).east(30)));
        target.setNoAi(true);
        level.addFreshEntity(target);
        // the villager's sensor scans with its follow range 40 and sees the target 30 blocks away (1.21.1: 16)
        Sensor<? super Villager> sensor = SensorType.NEAREST_LIVING_ENTITIES.create();
        scan(sensor, level, watcher);
        check(watcher.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.NEAREST_LIVING_ENTITIES)
            .map(l -> l.contains(target)).orElse(false), "follow-range scan missed the target at 30 blocks");
        // ... and leaves range 40 in the shared conditions, which the zombie's test now uses (native leak)
        check(Sensor.isEntityAttackableIgnoringLineOfSight(body, target), "shared conditions did not keep the last scan's range");
        boolean off = with(ParityConfig.NATIVE_SENSOR_RANGES, false, () -> {
            scan(sensor, level, watcher);
            return Sensor.isEntityAttackableIgnoringLineOfSight(body, target);
        });
        check(!off, "switch off: range 16 expected");
        helper.succeed();
    }

    /** Ticks a sensor until it has scanned once (its first scan is randomly delayed up to its scan rate). */
    private static void scan(Sensor<? super Villager> sensor, ServerLevel level, Villager body) {
        body.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.NEAREST_LIVING_ENTITIES);
        for (int i = 0; i < 21 && body.getBrain().getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.NEAREST_LIVING_ENTITIES).isEmpty(); i++) {
            sensor.tick(level, body);
        }
    }

    // ------------------------------------------------------------------ player equipment key

    @GameTest(template = T)
    public static void sweep_sys_player_equipment_key(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "vbp_sweep_eq"));
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        player.getInventory().items.set(0, new ItemStack(Items.STICK));
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        CompoundTag eq = saved.getCompound("equipment");
        check(eq.getCompound("head").getString("id").equals("minecraft:iron_helmet") && eq.getCompound("offhand").getString("id").equals("minecraft:shield"),
            "native equipment not written: " + saved.get("equipment"));
        check(!eq.contains("mainhand"), "main hand is in Inventory natively");
        // native-format input: the armour comes from equipment only
        CompoundTag nat = saved.copy();
        net.minecraft.nbt.ListTag inv = new net.minecraft.nbt.ListTag();
        inv.add(parse("{Slot:0b,id:\"minecraft:stick\",count:1}"));
        nat.put("Inventory", inv);
        nat.put("equipment", parse("{feet:{id:\"minecraft:golden_boots\",count:1}}"));
        ServerPlayer other = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "vbp_sweep_eq2"));
        other.load(nat);
        check(other.getItemBySlot(EquipmentSlot.FEET).is(Items.GOLDEN_BOOTS), "native equipment.feet not read");
        check(other.getInventory().items.get(0).is(Items.STICK), "main inventory lost");
        with(ParityConfig.NATIVE_NBT_KEYS, false, () -> {
            check(!player.saveWithoutId(new CompoundTag()).contains("equipment"), "switch off: equipment written");
            return null;
        });
        helper.succeed();
    }
}
