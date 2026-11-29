package com.coolfreeze23.vbparity.systems.entity;

import com.blackgear.vanillabackport.common.level.entities.boat.CustomBoatBehavior;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.mixin.FurnaceDurationAccessor;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** SYS-30 (native entity types, mannequin) and SYS-32 (native NBT keys). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SysEntityGameTests {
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

    private static EntityType<?> type(String id) {
        return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.withDefaultNamespace(id));
    }

    private static CommandSourceStack source(GameTestHelper helper) {
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        return helper.getLevel().getServer().createCommandSourceStack().withLevel(helper.getLevel()).withPosition(at).withPermission(4)
            .withSuppressedOutput();
    }

    private static int run(GameTestHelper helper, String command) {
        try {
            return helper.getLevel().getServer().getCommands().getDispatcher().execute(command, source(helper));
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("command failed: " + command + ": " + e.getMessage());
        }
    }

    /** Summons with a unique tag and returns the entity. */
    private static Entity summon(GameTestHelper helper, String id, String nbt) {
        String tag = "vbp_ent_" + UUID.randomUUID().toString().substring(0, 8);
        String inner = nbt.isEmpty() ? "Tags:[\"" + tag + "\"]" : nbt + ",Tags:[\"" + tag + "\"]";
        run(helper, "summon " + id + " ~ ~ ~ {" + inner + "}");
        List<Entity> found = helper.getLevel().getEntities((Entity) null, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16),
            e -> e.getTags().contains(tag));
        check(found.size() == 1, "summon " + id + " gave " + found.size() + " entities");
        return found.get(0);
    }

    private static Entity load(GameTestHelper helper, String snbt) {
        try {
            CompoundTag tag = TagParser.parseTag(snbt);
            Entity e = EntityType.loadEntityRecursive(tag, helper.getLevel(), x -> x);
            check(e != null, "could not load " + snbt);
            return e;
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("bad snbt " + snbt);
        }
    }

    private static CompoundTag parse(String snbt) {
        try {
            return TagParser.parseTag(snbt);
        } catch (CommandSyntaxException e) {
            throw new GameTestAssertException("bad snbt " + snbt);
        }
    }

    // ------------------------------------------------------------------ SYS-30

    @GameTest(template = T)
    public static void sys_ent_summon_native_boats(GameTestHelper helper) {
        Entity oak = summon(helper, "minecraft:oak_boat", "Type:\"birch\"");
        check(oak.getType() == type("oak_boat") && oak instanceof Boat b && b.getVariant() == Boat.Type.OAK,
            "oak_boat is " + oak.getType() + " " + ((Boat) oak).getVariant());
        Entity cherry = summon(helper, "minecraft:cherry_chest_boat", "");
        check(cherry instanceof ChestBoat c && c.getVariant() == Boat.Type.CHERRY && cherry.getType() == type("cherry_chest_boat"), "cherry chest boat");
        Entity raft = summon(helper, "minecraft:bamboo_raft", "");
        check(raft instanceof Boat r && r.getVariant() == Boat.Type.BAMBOO, "bamboo raft");
        Entity pale = summon(helper, "minecraft:pale_oak_boat", "");
        check(pale instanceof CustomBoatBehavior p && p.getBoatType().id().getPath().equals("pale_oak"), "pale oak boat wood");
        check(((Boat) pale).getDropItem().builtInRegistryHolder().key().location().getPath().equals("pale_oak_boat"), "pale oak drop");
        // summon of the old id becomes the native type
        Entity old = summon(helper, "minecraft:boat", "Type:\"spruce\"");
        check(old.getType() == type("spruce_boat"), "summon boat {Type:spruce} is " + old.getType());
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_old_saves_migrate(GameTestHelper helper) {
        check(load(helper, "{id:\"minecraft:boat\",Type:\"spruce\"}").getType() == type("spruce_boat"), "boat → spruce_boat");
        check(load(helper, "{id:\"minecraft:chest_boat\",Type:\"bamboo\"}").getType() == type("bamboo_chest_raft"), "chest_boat → bamboo_chest_raft");
        check(load(helper, "{id:\"minecraft:custom_boat\",BoatType:\"minecraft:pale_oak\"}").getType() == type("pale_oak_boat"), "custom_boat → pale_oak_boat");
        check(load(helper, "{id:\"minecraft:custom_chest_boat\",BoatType:\"minecraft:poplar\"}").getType() == type("poplar_chest_boat"),
            "custom_chest_boat → poplar_chest_boat");
        check(load(helper, "{id:\"minecraft:potion\",Item:{id:\"minecraft:lingering_potion\",count:1}}").getType() == type("lingering_potion"),
            "potion(lingering) → lingering_potion");
        check(load(helper, "{id:\"minecraft:potion\",Item:{id:\"minecraft:splash_potion\",count:1}}").getType() == type("splash_potion"),
            "potion(splash) → splash_potion");
        // the migrated entity saves under its native id
        Entity e = load(helper, "{id:\"minecraft:boat\",Type:\"acacia\"}");
        CompoundTag saved = new CompoundTag();
        e.save(saved);
        check("minecraft:acacia_boat".equals(saved.getString("id")), "saved id " + saved.getString("id"));
        // switch off: the old type stays
        with(ParityConfig.NATIVE_ENTITY_TYPES, false, () -> {
            check(load(helper, "{id:\"minecraft:boat\",Type:\"spruce\"}").getType() == EntityType.BOAT, "switch off: boat stays boat");
            check(load(helper, "{id:\"minecraft:potion\",Item:{id:\"minecraft:splash_potion\",count:1}}").getType() == EntityType.POTION,
                "switch off: potion stays potion");
            return null;
        });
        // native-id saves still load with the switch off
        with(ParityConfig.NATIVE_ENTITY_TYPES, false, () -> {
            check(load(helper, "{id:\"minecraft:oak_boat\"}").getType() == type("oak_boat"), "switch off: oak_boat still loads");
            return null;
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_fresh_spawns_native(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        Boat boat = new Boat(level, at.x, at.y, at.z);
        boat.setVariant(Boat.Type.BIRCH);
        level.addFreshEntity(boat);
        check(boat.getType() == type("birch_boat"), "boat item path gives " + boat.getType());
        ThrownPotion splash = new ThrownPotion(level, at.x, at.y + 1, at.z);
        splash.setItem(new ItemStack(Items.SPLASH_POTION));
        splash.setNoGravity(true);
        level.addFreshEntity(splash);
        check(splash.getType() == type("splash_potion"), "splash throw gives " + splash.getType());
        ThrownPotion lingering = new ThrownPotion(level, at.x, at.y + 1, at.z);
        lingering.setItem(new ItemStack(Items.LINGERING_POTION));
        lingering.setNoGravity(true);
        level.addFreshEntity(lingering);
        check(lingering.getType() == type("lingering_potion"), "lingering throw gives " + lingering.getType());
        Boat off = with(ParityConfig.NATIVE_ENTITY_TYPES, false, () -> {
            Boat b = new Boat(level, at.x, at.y, at.z);
            b.setVariant(Boat.Type.BIRCH);
            level.addFreshEntity(b);
            return b;
        });
        check(off.getType() == EntityType.BOAT, "switch off: fresh boat stays boat");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_boat_tag(GameTestHelper helper) {
        summon(helper, "minecraft:oak_boat", "");
        summon(helper, "minecraft:pale_oak_boat", "");
        summon(helper, "minecraft:oak_chest_boat", "");
        int n = run(helper, "execute if entity @e[type=#minecraft:boat,distance=..8]");
        check(n == 2, "#minecraft:boat matched " + n + " (want the two boats, not the chest boat)");
        helper.succeed();
    }

    @GameTest(template = T, timeoutTicks = 100)
    public static void sys_ent_lingering_by_type(GameTestHelper helper) {
        // A lingering_potion entity lingers even with a splash item (native decides by type).
        ServerLevel level = helper.getLevel();
        ThrownPotion potion = (ThrownPotion) type("lingering_potion").create(level);
        check(potion != null, "no lingering type");
        ItemStack item = new ItemStack(Items.SPLASH_POTION);
        item.set(net.minecraft.core.component.DataComponents.POTION_CONTENTS, new PotionContents(Potions.REGENERATION));
        potion.setItem(item);
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 3, 1)));
        potion.moveTo(at.x, at.y, at.z);
        potion.setDeltaMovement(0, -0.5, 0);
        level.addFreshEntity(potion);
        check(potion.getType() == type("lingering_potion"), "type changed to " + potion.getType());
        helper.succeedWhen(() -> {
            List<AreaEffectCloud> clouds = level.getEntitiesOfClass(AreaEffectCloud.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8));
            check(!clouds.isEmpty(), "no cloud yet");
        });
    }

    @GameTest(template = T)
    public static void sys_ent_mannequin(GameTestHelper helper) {
        Entity e = summon(helper, "minecraft:mannequin", "profile:{id:[I;1,2,3,4],name:\"Dummy\",properties:[{name:\"textures\",value:\"e30=\"}]},"
            + "hidden_layers:[\"hat\",\"cape\"],main_hand:\"left\",pose:\"crouching\",immovable:1b,description:{text:\"Hi\"},"
            + "equipment:{mainhand:{id:\"minecraft:iron_sword\",count:1}}");
        check(e instanceof Mannequin, "not a mannequin: " + e);
        Mannequin m = (Mannequin) e;
        check(!m.isModelPartShown(PlayerModelPart.HAT) && !m.isModelPartShown(PlayerModelPart.CAPE) && m.isModelPartShown(PlayerModelPart.JACKET),
            "hidden layers");
        check(m.getMainArm() == HumanoidArm.LEFT, "main hand");
        check(m.getPose() == Pose.CROUCHING, "pose " + m.getPose());
        check(m.getImmovable(), "immovable");
        check(m.getDescription() != null && "Hi".equals(m.getDescription().getString()), "description");
        check(m.getProfile().name().orElse("").equals("Dummy"), "profile");
        check(m.getMainHandItem().is(Items.IRON_SWORD), "held item");
        check(m.getBbHeight() == 1.5F, "crouching height " + m.getBbHeight());
        CompoundTag saved = new CompoundTag();
        m.save(saved);
        check(saved.getString("id").equals("minecraft:mannequin"), "id");
        check(saved.getList("hidden_layers", 8).size() == 2, "saved layers " + saved.get("hidden_layers"));
        check(saved.getString("main_hand").equals("left") && saved.getString("pose").equals("crouching") && saved.getBoolean("immovable"),
            "saved fields " + saved);
        check(saved.getCompound("equipment").getCompound("mainhand").getString("id").equals("minecraft:iron_sword"), "saved equipment");
        // an invalid pose reads as standing; the default description is the NPC label
        Mannequin plain = (Mannequin) summon(helper, "minecraft:mannequin", "pose:\"dying\"");
        check(plain.getPose() == Pose.STANDING, "invalid pose");
        check(plain.getDescription() != null && plain.getDescription().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
            && tc.getKey().equals("entity.minecraft.mannequin.label"), "default label");
        Mannequin hidden = (Mannequin) summon(helper, "minecraft:mannequin", "hide_description:1b");
        check(hidden.getDescription() == null, "hide_description");
        // living: it takes damage
        float before = plain.getHealth();
        plain.hurt(helper.getLevel().damageSources().generic(), 5.0F);
        check(plain.getHealth() == before - 5.0F, "mannequin took no damage");
        helper.succeed();
    }

    // ------------------------------------------------------------------ SYS-32

    @GameTest(template = T)
    public static void sys_ent_nbt_equipment(GameTestHelper helper) {
        Zombie z = (Zombie) summon(helper, "minecraft:zombie",
            "NoAI:1b,equipment:{mainhand:{id:\"iron_sword\"},head:{id:\"minecraft:leather_helmet\",count:1}},drop_chances:{mainhand:2.0f}");
        check(z.getItemBySlot(EquipmentSlot.MAINHAND).is(Items.IRON_SWORD), "native equipment.mainhand not read: " + z.getMainHandItem());
        check(z.getItemBySlot(EquipmentSlot.HEAD).is(Items.LEATHER_HELMET), "native equipment.head not read");
        CompoundTag saved = z.saveWithoutId(new CompoundTag());
        check(saved.getList("HandDropChances", 5).getFloat(0) == 2.0F, "drop chance " + saved.get("HandDropChances"));
        check(saved.getCompound("equipment").getCompound("mainhand").getString("id").equals("minecraft:iron_sword"), "native key written: " + saved.get("equipment"));
        check(saved.getCompound("drop_chances").getFloat("mainhand") == 2.0F && !saved.getCompound("drop_chances").contains("head"),
            "drop_chances written: " + saved.get("drop_chances"));
        // old keys still load
        Zombie old = (Zombie) summon(helper, "minecraft:zombie", "NoAI:1b,HandItems:[{id:\"minecraft:stone_sword\",count:1},{}]");
        check(old.getMainHandItem().is(Items.STONE_SWORD), "old HandItems not read");
        // data merge of an old key wins over the stale native mirror, and of a native key over the old one
        String uuid = old.getStringUUID();
        run(helper, "data merge entity " + uuid + " {HandItems:[{id:\"minecraft:golden_sword\",count:1},{}]}");
        check(old.getMainHandItem().is(Items.GOLDEN_SWORD), "data merge HandItems: " + old.getMainHandItem());
        run(helper, "data merge entity " + uuid + " {equipment:{mainhand:{id:\"minecraft:diamond_sword\"}}}");
        check(old.getMainHandItem().is(Items.DIAMOND_SWORD), "data merge equipment: " + old.getMainHandItem());
        int has = run(helper, "execute if data entity " + uuid + " equipment.mainhand");
        check(has == 1, "execute if data equipment.mainhand");
        // switch off: native keys are not read
        with(ParityConfig.NATIVE_NBT_KEYS, false, () -> {
            Zombie off = (Zombie) summon(helper, "minecraft:zombie", "NoAI:1b,equipment:{mainhand:{id:\"iron_sword\"}}");
            check(off.getMainHandItem().isEmpty(), "switch off: equipment read");
            return null;
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_nbt_misc_keys(GameTestHelper helper) {
        Zombie z = (Zombie) summon(helper, "minecraft:zombie", "NoAI:1b,NoGravity:1b,fall_distance:5.0d,home_pos:[I;1,2,3],home_radius:7,data:{a:1}");
        check(z.fallDistance == 5.0F, "fall_distance " + z.fallDistance);
        check(z.hasRestriction() && z.getRestrictRadius() == 7.0F && z.getRestrictCenter().equals(new BlockPos(1, 2, 3)), "home_pos");
        CompoundTag saved = z.saveWithoutId(new CompoundTag());
        check(saved.getCompound("data").getInt("a") == 1, "data compound not kept: " + saved.get("data"));
        check(saved.contains("fall_distance", 6), "fall_distance not written");
        check(saved.getInt("home_radius") == 7, "home not written");
        Phantom p = (Phantom) load(helper, "{id:\"minecraft:phantom\",anchor_pos:[I;4,5,6],size:5}");
        check(p.getPhantomSize() == 5, "phantom size " + p.getPhantomSize());
        CompoundTag ps = p.saveWithoutId(new CompoundTag());
        check(ps.getInt("AX") == 4 && ps.getInt("AZ") == 6, "phantom anchor");
        Turtle t = (Turtle) load(helper, "{id:\"minecraft:turtle\",home_pos:[I;7,8,9],has_egg:1b}");
        check(t.hasEgg(), "turtle egg");
        check(t.saveWithoutId(new CompoundTag()).getInt("HomePosY") == 8, "turtle home");
        AbstractMinecart cart = (AbstractMinecart) load(helper, "{id:\"minecraft:minecart\",DisplayState:{Name:\"minecraft:stone\"}}");
        check(cart.hasCustomDisplay() && cart.getDisplayBlockState().is(Blocks.STONE), "minecart DisplayState alone");
        Entity tnt = load(helper, "{id:\"minecraft:tnt\",fuse:80s,explosion_power:200.0f}");
        check(((NativeTntPower) tnt).vbp$explosionPower() == 128.0F, "tnt power clamp " + ((NativeTntPower) tnt).vbp$explosionPower());
        Entity cartTnt = load(helper, "{id:\"minecraft:tnt_minecart\",fuse:30,explosion_power:2.5f,explosion_speed_factor:0.0f}");
        check(((NativeTntPower) cartTnt).vbp$explosionPower() == 2.5F && ((NativeTntPower) cartTnt).vbp$explosionSpeedFactor() == 0.0F, "minecart tnt power");
        check(cartTnt.saveWithoutId(new CompoundTag()).getInt("TNTFuse") == 30, "minecart fuse");
        with(ParityConfig.NATIVE_NBT_KEYS, false, () -> {
            Zombie off = (Zombie) summon(helper, "minecraft:zombie", "NoAI:1b,NoGravity:1b,fall_distance:5.0d");
            check(off.fallDistance == 0.0F, "switch off: fall_distance read");
            return null;
        });
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_nbt_block_entities(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 2, 1);
        helper.setBlock(rel, Blocks.FURNACE);
        BlockPos abs = helper.absolutePos(rel);
        String at = abs.getX() + " " + abs.getY() + " " + abs.getZ();
        run(helper, "data merge block " + at + " {lit_time_remaining:200s,cooking_time_spent:50s,cooking_total_time:180s,lit_total_time:300s}");
        BlockEntity be = helper.getLevel().getBlockEntity(abs);
        CompoundTag saved = be.saveWithoutMetadata(helper.getLevel().registryAccess());
        check(saved.getInt("BurnTime") == 200 && saved.getInt("CookTime") == 50 && saved.getInt("CookTimeTotal") == 180, "furnace keys " + saved);
        check(((FurnaceDurationAccessor) be).vbp$litDuration() == 300, "lit_total_time");
        check(saved.getShort("lit_time_remaining") == 200 && saved.getShort("lit_total_time") == 300, "native furnace keys written " + saved);
        run(helper, "data merge block " + at + " {BurnTime:100}");
        check(be.saveWithoutMetadata(helper.getLevel().registryAccess()).getInt("BurnTime") == 100, "old BurnTime merge");
        // locks
        BlockPos chestRel = new BlockPos(2, 2, 1);
        helper.setBlock(chestRel, Blocks.CHEST);
        BlockPos chest = helper.absolutePos(chestRel);
        String cat = chest.getX() + " " + chest.getY() + " " + chest.getZ();
        run(helper, "data merge block " + cat + " {lock:{components:{\"minecraft:custom_name\":\"key\"}}}");
        CompoundTag cs = helper.getLevel().getBlockEntity(chest).saveWithoutMetadata(helper.getLevel().registryAccess());
        check("key".equals(cs.getString("Lock")), "name lock " + cs);
        run(helper, "data modify block " + cat + " lock set value {items:\"minecraft:diamond\"}");
        cs = helper.getLevel().getBlockEntity(chest).saveWithoutMetadata(helper.getLevel().registryAccess());
        LockCode code = LockCode.fromTag(cs);
        check(code.unlocksWith(new ItemStack(Items.DIAMOND)) && !code.unlocksWith(new ItemStack(Items.STONE)), "predicate lock " + cs);
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_nbt_respawn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "vbp_respawn"));
        CompoundTag tag = player.saveWithoutId(new CompoundTag());
        tag.put("respawn", parse("{dimension:\"minecraft:the_nether\",pos:[I;10,64,-3],yaw:90.0f,pitch:-10.0f,forced:1b}"));
        player.load(tag);
        check(new BlockPos(10, 64, -3).equals(player.getRespawnPosition()), "respawn pos " + player.getRespawnPosition());
        check(player.getRespawnAngle() == 90.0F && player.isRespawnForced(), "respawn yaw/forced");
        check(player.getRespawnDimension().location().getPath().equals("the_nether"), "respawn dimension");
        CompoundTag saved = player.saveWithoutId(new CompoundTag());
        check(saved.getCompound("respawn").getFloat("yaw") == 90.0F, "native respawn yaw " + saved.get("respawn"));
        // The respawn pitch is kept as SpawnPitch where the respawn-rotation work stores it.
        if (saved.contains("SpawnPitch")) {
            check(saved.getCompound("respawn").getFloat("pitch") == -10.0F, "pitch " + saved.get("respawn"));
        }
        // old keys write the native ones
        CompoundTag old = player.saveWithoutId(new CompoundTag());
        old.remove("respawn");
        old.putInt("SpawnX", 1);
        old.putInt("SpawnY", 70);
        old.putInt("SpawnZ", 2);
        old.putString("SpawnDimension", "minecraft:overworld");
        player.load(old);
        CompoundTag saved2 = player.saveWithoutId(new CompoundTag());
        check(new BlockPos(1, 70, 2).equals(player.getRespawnPosition()), "old spawn keys");
        check(saved2.getCompound("respawn").getIntArray("pos").length == 3 && saved2.getCompound("respawn").getIntArray("pos")[1] == 70,
            "native respawn written " + saved2.get("respawn"));
        helper.succeed();
    }

    @GameTest(template = T)
    public static void sys_ent_saved_data_native_paths(GameTestHelper helper) throws java.io.IOException {
        java.nio.file.Path data = helper.getLevel().getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data");
        for (String ns : new String[] {"vbpnative", "vbpnativeoff"}) {
            java.nio.file.Files.createDirectories(data.resolve(ns));
            CompoundTag file = parse("{DataVersion:3955,data:{contents:{x:{a:5}}}}");
            net.minecraft.nbt.NbtIo.writeCompressed(file, data.resolve(ns).resolve("command_storage.dat"));
        }
        CompoundTag on = helper.getLevel().getServer().getCommandStorage().get(ResourceLocation.fromNamespaceAndPath("vbpnative", "x"));
        check(on.getInt("a") == 5, "native command storage path not read: " + on);
        CompoundTag off = with(ParityConfig.NATIVE_NBT_KEYS, false,
            () -> helper.getLevel().getServer().getCommandStorage().get(ResourceLocation.fromNamespaceAndPath("vbpnativeoff", "x")));
        check(!off.contains("a"), "switch off: native path read");
        helper.succeed();
    }
}
