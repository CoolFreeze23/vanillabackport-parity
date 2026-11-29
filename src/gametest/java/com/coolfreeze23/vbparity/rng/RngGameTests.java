package com.coolfreeze23.vbparity.rng;

import com.blackgear.vanillabackport.common.api.extensions.entity.spear.MobSpearHandler;
import com.blackgear.vanillabackport.core.util.Ease;
import com.blackgear.vanillabackport.core.util.Utilities;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.ai.mixin.BrainAccessor;
import com.coolfreeze23.vbparity.ai.mixin.SensorAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.golem.copper_golem.CopperGolemOxidationLevels;
import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.misc.EquipmentShearing;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.CriterionProgress;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.blackgear.vanillabackport.common.registries.items.ModItems;
import com.blackgear.vanillabackport.common.worldgen.surface.ModSurfaceRuleData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class RngGameTests {
    private static final String T = "mayhem_small";

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /** First angle (radians, float) at which 1.21.1's float sine/cosine table lookup differs from the native one. */
    private static float differingAngle(boolean cosine) {
        for (int i = 1; i < 2_000_000; i++) {
            float a = i * 0.0001F;
            if (cosine ? Mth.cos(a) != NativeMth.cos(a) : Mth.sin(a) != NativeMth.sin(a)) {
                return a;
            }
        }
        throw new GameTestAssertException("test setup: no angle where float and double trig differ");
    }

    /** First easing input x in (0, 1) at which the trig of x * (float) (PI / 2) differs. */
    private static float differingEaseInput(boolean cosine) {
        for (int i = 1; i < 1_000_000; i++) {
            float x = i * 0.000001F;
            float a = x * (float) (Math.PI / 2);
            if (cosine ? Mth.cos(a) != NativeMth.cos(a) : Mth.sin(a) != NativeMth.sin(a)) {
                return x;
            }
        }
        throw new GameTestAssertException("test setup: no easing input where float and double trig differ");
    }

    /** First yaw (degrees) whose knockback direction differs between float and double trig. */
    private static float differingYaw() {
        for (int i = 1; i < 3_600_000; i++) {
            float yaw = i * 0.0001F;
            float r = yaw * (float) (Math.PI / 180.0);
            if (Mth.sin(r) != NativeMth.sin(r) || Mth.cos(r) != NativeMth.cos(r)) {
                return yaw;
            }
        }
        throw new GameTestAssertException("test setup: no yaw where float and double trig differ");
    }

    // ------------------------------------------------------------------ AI-VAR-D4 (frog / tadpole)

    private static List<long[]> delays(Mob mob, long seed) {
        CompoundTag tag = mob.saveWithoutId(new CompoundTag());
        mob.getRandom().setSeed(seed);
        mob.load(tag);
        RandomSource expected = RandomSource.create(seed);
        List<long[]> out = new ArrayList<>();
        for (Sensor<?> sensor : ((BrainAccessor) mob.getBrain()).vbp$sensors().values()) {
            SensorAccessor access = (SensorAccessor) sensor;
            out.add(new long[] {access.vbp$timeToTick(), expected.nextInt(access.vbp$scanRate())});
        }
        return out;
    }

    @GameTest(template = T)
    public static void rng_frog_sensor_delays_from_the_mob_random(GameTestHelper helper) {
        for (EntityType<? extends Mob> type : List.of(EntityType.FROG, EntityType.TADPOLE)) {
            Mob mob = helper.spawn(type, new Vec3(2.5, 2, 2.5));
            mob.setNoAi(true);
            List<long[]> d = delays(mob, 4321L);
            check(d.size() == (type == EntityType.FROG ? 5 : 4), "test setup: " + type + " has " + d.size() + " sensors");
            for (long[] pair : d) {
                check(pair[0] == pair[1], type + " sensor start delay " + pair[0] + ", native " + pair[1] + " (mob random, sensor order)");
            }
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void rng_frog_sensor_delay_switch_off(GameTestHelper helper) {
        ParityConfig.NATIVE_FROG_SENSOR_DELAY.set(false);
        try {
            Mob frog = helper.spawn(EntityType.FROG, new Vec3(2.5, 2, 2.5));
            frog.setNoAi(true);
            CompoundTag tag = frog.saveWithoutId(new CompoundTag());
            frog.getRandom().setSeed(99L);
            frog.load(tag);
            check(frog.getRandom().nextInt(1 << 20) == RandomSource.create(99L).nextInt(1 << 20),
                "with native_frog_sensor_delay off the frog's own random must not be used for sensor delays");
            frog.discard();
        } finally {
            ParityConfig.NATIVE_FROG_SENSOR_DELAY.set(true);
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ AI-SLF-D2

    @GameTest(template = T)
    public static void rng_vb_vector_rotation_uses_native_trig(GameTestHelper helper) {
        for (boolean cosine : new boolean[] {false, true}) {
            float a = differingAngle(cosine);
            Vec2 source = new Vec2(1.0F, 0.5F);
            Vec2 got = Utilities.VectorUtils.rotate(source, a);
            Vec2 want = NativeMth.rotate(source, a);
            check(got.x == want.x && got.y == want.y, "Vec2 rotate by " + a + ": " + got.x + "," + got.y + ", native " + want.x + "," + want.y);
        }
        float s = differingEaseInput(false);
        check(Ease.outSine(s) == NativeMth.sin(s * (float) (Math.PI / 2)), "Ease.outSine(" + s + ") uses float trig");
        float c = differingEaseInput(true);
        check(Ease.inSine(c) == 1.0F - NativeMth.cos(c * (float) (Math.PI / 2)), "Ease.inSine(" + c + ") uses float trig");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void rng_stab_extra_knockback_uses_native_trig(GameTestHelper helper) {
        float yaw = differingYaw();
        Mob attacker = helper.spawn(EntityType.ZOMBIE, new Vec3(1.5, 2, 1.5));
        attacker.setNoAi(true);
        attacker.setYRot(yaw);
        LivingEntity target = helper.spawn(EntityType.PIG, new Vec3(3.5, 2, 3.5));
        LivingEntity control = helper.spawn(EntityType.PIG, new Vec3(3.5, 2, 1.5));
        for (LivingEntity e : List.of(target, control)) {
            ((Mob) e).setNoAi(true);
            e.setDeltaMovement(Vec3.ZERO);
        }
        ((MobSpearHandler) attacker).vb$causeExtraKnockback(target, 1.0F, Vec3.ZERO);
        float r = yaw * (float) (Math.PI / 180.0);
        control.knockback(1.0F, NativeMth.sin(r), -NativeMth.cos(r));
        Vec3 got = target.getDeltaMovement();
        Vec3 want = control.getDeltaMovement();
        check(got.equals(want), "stab knockback at yaw " + yaw + ": " + got + ", native " + want);
        helper.succeed();
    }

    @GameTest(template = T)
    public static void rng_native_trig_table(GameTestHelper helper) {
        // Native Mth: index (long)(x * 10430.378350470453) & 65535 into sin(i / 10430.378350470453).
        for (double x : new double[] {0.1, 1.0, 2.5, -3.0, 100.0, 1.0E7}) {
            int i = (int) ((long) (x * 10430.378350470453) & 65535L);
            check(NativeMth.sin(x) == (float) Math.sin(i / 10430.378350470453), "sin(" + x + ")");
            int j = (int) ((long) (x * 10430.378350470453 + 16384.0) & 65535L);
            check(NativeMth.cos(x) == (float) Math.sin(j / 10430.378350470453), "cos(" + x + ")");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ item 4 sweep

    static ServerPlayer player(GameTestHelper helper, Vec3 relativePos) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rng-test"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(relativePos);
        player.teleportTo(level, pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    static void remove(ServerPlayer player) {
        if (!player.isRemoved()) {
            player.server.getPlayerList().remove(player);
        }
    }

    static boolean criterionDone(ServerPlayer player, String advancement, String criterion) {
        AdvancementHolder holder = player.server.getAdvancements().get(ResourceLocation.parse(advancement));
        check(holder != null, "advancement " + advancement + " did not load");
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
        CriterionProgress c = progress.getCriterion(criterion);
        check(c != null, advancement + " has no criterion " + criterion);
        return c.isDone();
    }

    /** GARDEN-21 / MAYHEM-31: the added Monster Hunter / Two by Two criteria use the 1.21.1 "type" field and match only their mob. */
    @GameTest(template = T)
    public static void rng_added_advancement_criteria_match_their_mob(GameTestHelper helper) {
        ServerPlayer player = player(helper, new Vec3(1.5, 2, 1.5));
        try {
            Mob zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(3.5, 2, 3.5));
            CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, zombie, player.damageSources().playerAttack(player));
            for (String adv : List.of("minecraft:adventure/kill_a_mob", "minecraft:adventure/kill_all_mobs")) {
                for (String c : List.of("minecraft:creaking", "minecraft:camel_husk", "minecraft:parched", "minecraft:zombie_horse", "minecraft:zombie_nautilus")) {
                    check(!criterionDone(player, adv, c), "killing a zombie granted " + adv + " " + c + " (empty entity predicate)");
                }
            }
            Mob creaking = helper.spawn(ModEntityTypes.CREAKING.get(), new Vec3(2.5, 2, 3.5));
            CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(player, creaking, player.damageSources().playerAttack(player));
            check(criterionDone(player, "minecraft:adventure/kill_all_mobs", "minecraft:creaking"), "killing a creaking did not grant its criterion");
            Animal cow = helper.spawn(EntityType.COW, new Vec3(3.5, 2, 2.5));
            Animal calf = helper.spawn(EntityType.COW, new Vec3(3.5, 2, 1.5));
            CriteriaTriggers.BRED_ANIMALS.trigger(player, cow, cow, (AgeableMob) calf);
            check(!criterionDone(player, "minecraft:husbandry/bred_all_animals", "minecraft:nautilus"), "breeding cows granted the nautilus criterion");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    /** native_vanilla_tags: the current game's vanilla block tag members. */
    @GameTest(template = T)
    public static void rng_native_vanilla_block_tags(GameTestHelper helper) {
        check(Blocks.OAK_FENCE_GATE.defaultBlockState().is(BlockTags.MAINTAINS_FARMLAND), "fence gates do not keep farmland");
        check(!Blocks.OAK_SAPLING.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "saplings are still mineable/axe");
        check(!Blocks.DANDELION.defaultBlockState().is(BlockTags.SWORD_EFFICIENT), "flowers are still sword_efficient");
        check(Blocks.MELON.defaultBlockState().is(BlockTags.SWORD_EFFICIENT), "melon lost sword_efficient");
        check(!Blocks.PINK_PETALS.defaultBlockState().is(BlockTags.MINEABLE_WITH_HOE), "pink petals are still mineable/hoe");
        check(!Blocks.COPPER_DOOR.defaultBlockState().is(BlockTags.NEEDS_STONE_TOOL), "copper doors still need a stone tool");
        check(Blocks.BARRIER.defaultBlockState().is(BlockTags.IMPERMEABLE), "barrier is not impermeable");
        check(Blocks.SNOW_BLOCK.defaultBlockState().is(BlockTags.OVERWORLD_CARVER_REPLACEABLES), "snow blocks are not carver replaceable");
        check(!Blocks.GRASS_BLOCK.defaultBlockState().is(BlockTags.DIRT), "grass is still #dirt (no #dirt split)");
        helper.succeed();
    }

    /** MISC-32 + native_wolf_armor_shearing: shearing fires player_sheared_equipment; wolves shear like every mob natively. */
    @GameTest(template = T, timeoutTicks = 40)
    public static void rng_shearing_equipment_fires_the_trigger(GameTestHelper helper) {
        ServerPlayer player = player(helper, new Vec3(1.5, 2, 1.5));
        try {
            Wolf wolf = helper.spawn(EntityType.WOLF, new Vec3(3.5, 2, 3.5));
            wolf.setNoAi(true);
            wolf.tame(player);
            wolf.setBodyArmorItem(new ItemStack(Items.WOLF_ARMOR));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            check(!criterionDone(player, "minecraft:husbandry/remove_wolf_armor", "remove_wolf_armor"), "test setup: already done");
            player.interactOn(wolf, InteractionHand.MAIN_HAND);
            check(wolf.getBodyArmorItem().isEmpty(), "wolf armour not sheared");
            check(criterionDone(player, "minecraft:husbandry/remove_wolf_armor", "remove_wolf_armor"),
                "Shear Brilliance (player_sheared_equipment with wolf armour) not granted");
            Vec3 offset = EquipmentShearing.averagePassengerAttachmentOf(wolf);
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, wolf.getBoundingBox().inflate(2.0),
                e -> e.getItem().is(Items.WOLF_ARMOR));
            check(drops.size() == 1, "expected one wolf armour drop, got " + drops.size());
            check(Math.abs(drops.get(0).getY() - (wolf.getY() + offset.y)) < 1.0E-6, "wolf armour dropped at y " + drops.get(0).getY()
                + ", native " + (wolf.getY() + offset.y) + " (passenger attachment)");
        } finally {
            remove(player);
        }
        helper.succeed();
    }

    /** p2-copper residue: copper golem textures at the current game's paths. */
    @GameTest(template = T)
    public static void rng_copper_golem_native_texture_paths(GameTestHelper helper) {
        check(CopperGolemOxidationLevels.getOxidationLevel(WeatheringCopper.WeatherState.EXPOSED).texture().getPath()
            .equals("textures/entity/copper_golem/copper_golem_exposed.png"), "exposed golem texture path");
        check(CopperGolemOxidationLevels.getOxidationLevel(WeatheringCopper.WeatherState.OXIDIZED).eyeTexture().getPath()
            .equals("textures/entity/copper_golem/copper_golem_eyes_oxidized.png"), "oxidized golem eye texture path");
        check(CopperGolemOxidationLevels.getOxidationLevel(WeatheringCopper.WeatherState.UNAFFECTED).texture().getPath()
            .equals("textures/entity/copper_golem/copper_golem.png"), "unaffected golem texture path");
        helper.succeed();
    }

    // ------------------------------------------------------------------ second sweep

    /** #dirt split: plants, sugar cane and features read the native tags. */
    @GameTest(template = T)
    public static void rng_dirt_split_call_sites(GameTestHelper helper) {
        BlockPos ground = new BlockPos(1, 1, 1);
        helper.setBlock(ground, Blocks.GRASS_BLOCK);
        helper.setBlock(ground.above(), Blocks.AIR);
        BlockPos abs = helper.absolutePos(ground.above());
        check(Blocks.POPPY.defaultBlockState().canSurvive(helper.getLevel(), abs), "a poppy cannot stand on grass (BushBlock still reads #dirt)");
        check(Blocks.OAK_SAPLING.defaultBlockState().canSurvive(helper.getLevel(), abs), "a sapling cannot stand on grass");
        helper.setBlock(ground.east(), Blocks.WATER);
        check(Blocks.SUGAR_CANE.defaultBlockState().canSurvive(helper.getLevel(), abs), "sugar cane cannot stand on grass next to water");
        check(Feature.isDirt(Blocks.GRASS_BLOCK.defaultBlockState()), "Feature.isDirt(grass) is false for other mods' features");
        check(!Feature.isDirt(Blocks.STONE.defaultBlockState()), "Feature.isDirt(stone)");
        check(!Blocks.STONE.defaultBlockState().is(BlockTags.DIRT) && Blocks.COARSE_DIRT.defaultBlockState().is(BlockTags.DIRT), "#dirt members");
        helper.succeed();
    }

    /** Sulfur and cinnabar walls are force-solid like native registerWall. */
    @GameTest(template = T)
    public static void rng_vb_walls_force_solid(GameTestHelper helper) {
        for (var wall : List.of(ModBlocks.SULFUR_WALL.get(), ModBlocks.POLISHED_SULFUR_WALL.get(), ModBlocks.CINNABAR_WALL.get())) {
            BlockState thin = wall.defaultBlockState().setValue(WallBlock.UP, false);
            check(thin.isSolid() && thin.blocksMotion(), wall + " post-less wall state is not solid");
        }
        helper.succeed();
    }

    /** native_item_components: sword tool rules and animal armour enchantability. */
    @GameTest(template = T)
    public static void rng_native_item_components(GameTestHelper helper) {
        for (var sword : List.of(Items.IRON_SWORD, Items.WOODEN_SWORD, ModItems.COPPER_SWORD.get())) {
            float speed = sword.getDefaultInstance().getDestroySpeed(Blocks.BAMBOO.defaultBlockState());
            check(speed == Float.MAX_VALUE, sword + " bamboo speed " + speed + ", native Float.MAX_VALUE (sword_instantly_mines)");
            check(sword.getDefaultInstance().getDestroySpeed(Blocks.COBWEB.defaultBlockState()) == 15.0F, sword + " cobweb speed");
        }
        for (var armor : List.of(Items.IRON_HORSE_ARMOR, Items.LEATHER_HORSE_ARMOR, Items.WOLF_ARMOR, ModItems.IRON_NAUTILUS_ARMOR.get())) {
            check(armor.getEnchantmentValue() == 0, armor + " enchantment value " + armor.getEnchantmentValue() + ", native 0");
        }
        check(Items.IRON_CHESTPLATE.getEnchantmentValue() == 9, "test setup: humanoid armour keeps its enchantability");
        helper.succeed();
    }

    /** native_gamerule_ids: /gamerule answers to the native snake_case ids. */
    @GameTest(template = T)
    public static void rng_native_gamerule_ids(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        GameRules rules = server.getGameRules();
        boolean before = rules.getBoolean(GameRules.RULE_KEEPINVENTORY);
        try {
            var source = server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            server.getCommands().performPrefixedCommand(source, "gamerule keep_inventory " + !before);
            check(rules.getBoolean(GameRules.RULE_KEEPINVENTORY) == !before, "/gamerule keep_inventory did not set keepInventory");
            check(server.getCommands().getDispatcher().parse("gamerule locator_bar", source).getReader().canRead() == false
                && server.getCommands().getDispatcher().parse("gamerule locator_bar", source).getExceptions().isEmpty(), "/gamerule locator_bar does not parse");
        } finally {
            rules.getRule(GameRules.RULE_KEEPINVENTORY).set(before, server);
        }
        helper.succeed();
    }

    /** Hopper audit: a hopper saved without TransferCooldown loads as native -1. */
    @GameTest(template = T)
    public static void rng_hopper_missing_cooldown(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, Blocks.HOPPER);
        HopperBlockEntity hopper = (HopperBlockEntity) helper.getBlockEntity(pos);
        hopper.loadWithComponents(new CompoundTag(), helper.getLevel().registryAccess());
        int saved = hopper.saveWithoutMetadata(helper.getLevel().registryAccess()).getInt("TransferCooldown");
        check(saved == -1, "missing TransferCooldown loaded as " + saved + ", native -1");
        helper.succeed();
    }

    /** SULFUR-44/45 with TerraBlender: TerraBlender's overworld rule (vanilla shape) gets the native sulfur merge. */
    @GameTest(template = T)
    public static void rng_terrablender_rule_gets_native_merge(GameTestHelper helper) {
        SurfaceRules.RuleSource bedrock = SurfaceRules.ifTrue(SurfaceRules.verticalGradient("bedrock_floor", VerticalAnchor.bottom(), VerticalAnchor.aboveBottom(5)),
            SurfaceRules.state(Blocks.BEDROCK.defaultBlockState()));
        SurfaceRules.RuleSource main = SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.state(Blocks.GRASS_BLOCK.defaultBlockState()));
        SurfaceRules.RuleSource deepslate = SurfaceRules.state(Blocks.DEEPSLATE.defaultBlockState());
        SurfaceRules.RuleSource tb = SurfaceRules.sequence(bedrock, main, deepslate);
        SurfaceRules.RuleSource vb = ModSurfaceRuleData.makeRules();
        SurfaceRules.RuleSource rebuilt = TerraBlenderSulfur.rebuild(tb, vb);
        check(!rebuilt.equals(SurfaceRules.sequence(vb, tb)) && rebuilt != tb, "TerraBlender rule kept VB's prefix block");
        check(TerraBlenderSulfur.never() != null, "never rule");
        helper.succeed();
    }
}
