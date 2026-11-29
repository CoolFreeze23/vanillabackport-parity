package com.coolfreeze23.vbparity.player;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownExperienceBottle;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.RemoveBinomial;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.SeagrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class PlayerGameTests {
    private static final String T = "ghast_big";

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    static <R> R withSwitch(ModConfigSpec.BooleanValue sw, boolean value, Supplier<R> body) {
        boolean old = sw.get();
        sw.set(value);
        try {
            return body.get();
        } finally {
            sw.set(old);
        }
    }

    // --- reflection on Mojang names (the game runs with Mojang names) ---
    static Object call(Object target, String name, Object... args) {
        Class<?> c = target instanceof Class<?> k ? k : target.getClass();
        for (; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length && fits(m.getParameterTypes(), args)) {
                    try {
                        m.setAccessible(true);
                        return m.invoke(target instanceof Class<?> ? null : target, args);
                    } catch (ReflectiveOperationException e) {
                        throw new RuntimeException(e.getCause() != null ? e.getCause() : e);
                    }
                }
            }
        }
        throw new IllegalArgumentException("no method " + name);
    }

    private static boolean fits(Class<?>[] types, Object[] args) {
        for (int i = 0; i < types.length; i++) {
            if (args[i] == null) {
                continue;
            }
            Class<?> t = types[i];
            if (t.isPrimitive()) {
                t = switch (t.getName()) {
                    case "int" -> Integer.class;
                    case "float" -> Float.class;
                    case "double" -> Double.class;
                    case "boolean" -> Boolean.class;
                    case "long" -> Long.class;
                    default -> t;
                };
            }
            if (!t.isInstance(args[i])) {
                return false;
            }
        }
        return true;
    }

    static Object get(Object target, String name) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException ignored) {
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        throw new IllegalArgumentException("no field " + name);
    }

    static void set(Object target, String name, Object value) {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        throw new IllegalArgumentException("no field " + name);
    }

    static Vec3 at(GameTestHelper h, double x, double y, double z) {
        return h.absoluteVec(new Vec3(x, y, z));
    }

    static Zombie zombie(GameTestHelper h, double x, double y, double z) {
        Zombie z1 = h.spawn(EntityType.ZOMBIE, new Vec3(x, y, z));
        z1.setNoAi(true);
        return z1;
    }

    // ===== TH01 throwables =====

    private static double snowballFirstTickVy(GameTestHelper h) {
        Snowball ball = new Snowball(EntityType.SNOWBALL, h.getLevel());
        Vec3 p = at(h, 4, 15, 4);
        ball.setPos(p);
        ball.xOld = p.x;
        ball.yOld = p.y;
        ball.zOld = p.z;
        ball.setDeltaMovement(0.5, 0.0, 0.0);
        ball.tick();
        return ball.getY() - p.y;
    }

    @GameTest(template = T)
    public static void player_throwable_gravity_before_move(GameTestHelper h) {
        double dy = snowballFirstTickVy(h);
        check(Math.abs(dy - 0.99 * -0.03) < 1.0E-6, "snowball fell " + dy + " on its first tick, native -0.0297 (gravity and drag before the move)");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_throwable_tick_switch_off(GameTestHelper h) {
        double dy = withSwitch(ParityConfig.NATIVE_THROWABLE_TICK, false, () -> snowballFirstTickVy(h));
        check(Math.abs(dy) < 1.0E-9, "switch off: 1.21.1 moves with the old velocity first, moved " + dy);
        h.succeed();
    }

    // ===== ME02 splash geometry =====

    static String lastSplash = "";

    private static boolean splashReachesTallMob(GameTestHelper h) {
        Zombie target = zombie(h, 4.5, 2, 4.5);
        ThrownPotion potion = new ThrownPotion(EntityType.POTION, h.getLevel());
        potion.setItem(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SLOWNESS));
        Vec3 hit = target.position().add(4.3, 1.0, 0);
        potion.setPos(hit);
        potion.tickCount = 10;
        int near = h.getLevel().getEntitiesOfClass(LivingEntity.class, potion.getBoundingBox().inflate(4.0, 2.0, 4.0)).size();
        call(potion, "onHit", new BlockHitResult(hit, Direction.UP, BlockPos.containing(hit), false));
        if (!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) {
            lastSplash = "near " + near + ", effects " + target.getActiveEffects() + ", potion " + potion.getItem() + ", removed " + potion.isRemoved();
        }
        return target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
    }

    @GameTest(template = T)
    public static void player_splash_measures_box_to_box(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        check(splashReachesTallMob(h), "a splash 4.3 to the side of a zombie (4.41 from its feet, box gap under 4) gave no effect: " + lastSplash);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_splash_switch_off(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        boolean reached = withSwitch(ParityConfig.NATIVE_SPLASH_POTIONS, false, () -> splashReachesTallMob(h));
        check(!reached, "switch off: 1.21.1 measures to the feet (4.41 blocks), but the zombie got slowness");
        h.succeed();
    }

    // ===== ME03 potion duration scale =====

    @GameTest(template = T)
    public static void player_tipped_arrow_scales_custom_effects(GameTestHelper h) {
        Zombie target = zombie(h, 4, 2, 4);
        ItemStack tipped = new ItemStack(Items.TIPPED_ARROW);
        tipped.set(DataComponents.POTION_CONTENTS, new PotionContents(java.util.Optional.empty(), java.util.Optional.empty(),
            List.of(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800))));
        Arrow arrow = new Arrow(h.getLevel(), 0, 0, 0, tipped, null);
        call(arrow, "doPostHurtEffects", target);
        MobEffectInstance speed = target.getEffect(MobEffects.MOVEMENT_SPEED);
        check(speed != null && speed.getDuration() == 100, "custom effect on a tipped arrow lasted " + (speed == null ? "none" : speed.getDuration()) + ", native 800 * 0.125 = 100");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_cloud_without_duration_lasts(GameTestHelper h) {
        AreaEffectCloud cloud = new AreaEffectCloud(EntityType.AREA_EFFECT_CLOUD, h.getLevel());
        CompoundTag tag = new CompoundTag();
        tag.putFloat("Radius", 3.0F);
        call(cloud, "readAdditionalSaveData", tag);
        check(cloud.getDuration() == -1, "a cloud loaded without Duration has duration " + cloud.getDuration() + ", native -1 (forever)");
        h.succeed();
    }

    // ===== HX04-HX07 experience orbs =====

    private static double orbLandingSpeed(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        ExperienceOrb orb = new ExperienceOrb(EntityType.EXPERIENCE_ORB, h.getLevel());
        orb.setPos(at(h, 4.5, 2.1, 4.5));
        orb.setDeltaMovement(0, -0.3, 0);
        orb.tickCount = 5;
        orb.tick();
        return orb.getDeltaMovement().y;
    }

    @GameTest(template = T)
    public static void player_xp_orb_bounces_on_landing(GameTestHelper h) {
        double vy = orbLandingSpeed(h);
        check(vy > 0.1 && vy < 0.15, "an orb landing at -0.33 bounced with " + vy + ", native +0.4 x impact speed");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_xp_orb_bounce_switch_off(GameTestHelper h) {
        double vy = withSwitch(ParityConfig.NATIVE_XP_ORB_PHYSICS, false, () -> withSwitch(ParityConfig.NATIVE_XP_ORB_FOLLOW, false, () -> orbLandingSpeed(h)));
        check(Math.abs(vy) < 1.0E-9, "switch off: the 1.21.1 orb lands dead (vy " + vy + ")");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_xp_orb_follows_every_tick(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setPos(at(h, 8, 2, 4));
        ExperienceOrb orb = new ExperienceOrb(EntityType.EXPERIENCE_ORB, h.getLevel());
        orb.setPos(at(h, 4, 2.5, 4));
        orb.setDeltaMovement(Vec3.ZERO);
        orb.setNoGravity(true);
        orb.tickCount = 5;
        orb.tick();
        player.discard();
        check(orb.getDeltaMovement().x > 0.001, "an orb 4 blocks from a player did not move toward it on a non-scan tick (x speed " + orb.getDeltaMovement().x + ")");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_xp_bottle_orbs_leave_the_face(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 2, 6), Blocks.STONE);
        Vec3 hit = at(h, 4.5, 2.5, 6.0);
        for (int i = 0; i < 12; i++) {
            ThrownExperienceBottle bottle = new ThrownExperienceBottle(EntityType.EXPERIENCE_BOTTLE, h.getLevel());
            bottle.setPos(hit.add(0, 0, -0.3));
            bottle.setDeltaMovement(0, 0, 0.5);
            call(bottle, "onHit", new BlockHitResult(hit, Direction.NORTH, h.absolutePos(new BlockPos(4, 2, 6)), false));
        }
        List<ExperienceOrb> orbs = h.getLevel().getEntitiesOfClass(ExperienceOrb.class, new net.minecraft.world.phys.AABB(hit, hit).inflate(2));
        check(!orbs.isEmpty(), "no orbs");
        for (ExperienceOrb orb : orbs) {
            check(orb.getDeltaMovement().z <= 0 && orb.getZ() < hit.z, "orb moves into the wall it hit: z " + orb.getZ() + " speed " + orb.getDeltaMovement().z);
            orb.discard();
        }
        h.succeed();
    }

    // ===== MV01-MV05 falls and jumps =====

    @GameTest(template = T)
    public static void player_fall_damage_floor(GameTestHelper h) {
        Zombie z = zombie(h, 4, 2, 4);
        int damage = (int) call(z, "calculateFallDamage", 3.5F, 1.0F);
        check(damage == 0, "a 3.5-block fall does " + damage + " damage, native floor(0.5) = 0");
        int off = withSwitch(ParityConfig.NATIVE_FALL_DAMAGE, false, () -> (int) call(z, "calculateFallDamage", 3.5F, 1.0F));
        check(off == 1, "switch off: 1.21.1 ceil(0.5) = 1, got " + off);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_landing_tick_and_stalagmite(GameTestHelper h) {
        BlockPos tip = new BlockPos(4, 1, 4);
        h.setBlock(tip, Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP)
            .setValue(PointedDripstoneBlock.THICKNESS, DripstoneThickness.TIP));
        Zombie z = zombie(h, 4.5, 2, 4.5);
        z.fallDistance = 1.0F;
        BlockState state = h.getBlockState(tip);
        call(z, "checkFallDamage", -1.0, true, state, h.absolutePos(tip));
        check(z.getHealth() <= z.getMaxHealth() - 3.0F, "landing on a stalagmite after 1 + 1 blocks: health " + z.getHealth() + ", native loses 3 ((2 + 2.5 - 3) x 2)");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_horse_rider_own_fall(GameTestHelper h) {
        Horse horse = h.spawn(EntityType.HORSE, new Vec3(4, 2, 4));
        Zombie rider = zombie(h, 4, 3, 4);
        rider.startRiding(horse, true);
        horse.causeFallDamage(8.0F, 1.0F, h.getLevel().damageSources().fall());
        check(rider.getHealth() == rider.getMaxHealth() - 5.0F, "rider health " + rider.getHealth() + ", native takes its own floor(8 - 3) = 5");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_slime_sneak_no_damage(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.SLIME_BLOCK);
        Zombie z = zombie(h, 4.5, 2, 4.5);
        z.setShiftKeyDown(true);
        Blocks.SLIME_BLOCK.fallOn(h.getLevel(), Blocks.SLIME_BLOCK.defaultBlockState(), h.absolutePos(new BlockPos(4, 1, 4)), z, 10.0F);
        check(z.getHealth() == z.getMaxHealth(), "sneaking onto slime from 10 blocks hurt: health " + z.getHealth());
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_jump_keeps_higher_speed(GameTestHelper h) {
        Zombie z = zombie(h, 4, 2, 4);
        z.setDeltaMovement(0, 0.8, 0);
        call(z, "jumpFromGround");
        check(z.getDeltaMovement().y == 0.8, "jumping while rising at 0.8 set y to " + z.getDeltaMovement().y);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_vines_not_climbable_while_gliding(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 2, 4), Blocks.VINE.defaultBlockState().setValue(net.minecraft.world.level.block.VineBlock.NORTH, true));
        h.setBlock(new BlockPos(4, 2, 3), Blocks.STONE);
        Zombie z = zombie(h, 4.5, 2, 4.5);
        check(z.onClimbable(), "precondition: the zombie in the vine is not climbing (" + h.getBlockState(new BlockPos(4, 2, 4)) + ")");
        call(z, "setSharedFlag", 7, true);
        check(!z.onClimbable(), "a gliding zombie in vines counts as climbing");
        h.succeed();
    }

    // ===== HX02 / HX03 kill credit =====

    @GameTest(template = T)
    public static void player_tamed_cat_gives_no_credit(GameTestHelper h) {
        Player owner = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        Cat cat = h.spawn(EntityType.CAT, new Vec3(3, 2, 3));
        cat.tame(owner);
        Zombie z = zombie(h, 5, 2, 5);
        z.hurt(h.getLevel().damageSources().mobAttack(cat), 1.0F);
        check((int) get(z, "lastHurtByPlayerTime") == 0, "a tamed cat's hit gave player kill credit");
        Wolf wolf = h.spawn(EntityType.WOLF, new Vec3(3, 2, 5));
        wolf.tame(owner);
        z.invulnerableTime = 0;
        z.hurt(h.getLevel().damageSources().mobAttack(wolf), 1.0F);
        check((int) get(z, "lastHurtByPlayerTime") == 100, "a tamed wolf's hit gave no credit");
        int off = withSwitch(ParityConfig.NATIVE_KILL_CREDIT, false, () -> {
            Zombie z2 = zombie(h, 6, 2, 6);
            z2.hurt(h.getLevel().damageSources().mobAttack(cat), 1.0F);
            return (int) get(z2, "lastHurtByPlayerTime");
        });
        check(off == 100, "switch off: 1.21.1 credits a tamed cat");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_kill_credit_is_saved(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        Zombie z = zombie(h, 4, 2, 4);
        z.hurt(h.getLevel().damageSources().playerAttack(player), 1.0F);
        CompoundTag tag = new CompoundTag();
        z.addAdditionalSaveData(tag);
        player.discard();
        check(tag.hasUUID("last_hurt_by_player") && tag.getInt("last_hurt_by_player_memory_time") == 100,
            "kill credit not saved: " + tag.getAllKeys());
        Zombie loaded = zombie(h, 5, 2, 5);
        loaded.readAdditionalSaveData(tag);
        check((int) get(loaded, "lastHurtByPlayerTime") == 100, "kill credit not loaded");
        h.succeed();
    }

    // ===== DM02 sweep only on a successful hit; DM11 NaN =====

    @GameTest(template = T)
    public static void player_sweep_skips_failed_hits(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setPos(at(h, 4.5, 2, 3.0));
        player.setYRot(0.0F);
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        set(player, "attackStrengthTicker", 100);
        Zombie main = zombie(h, 4.5, 2, 4.2);
        Zombie side = zombie(h, 5.3, 2, 4.2);
        // In its invulnerability frames with a high last hit, so the sweep's hurt fails (amount <= lastHurt).
        side.invulnerableTime = 20;
        set(side, "lastHurt", 1000.0F);
        side.setDeltaMovement(Vec3.ZERO);
        player.attack(main);
        check(main.getHealth() < main.getMaxHealth(), "precondition: the main target was not hit");
        Vec3 push = side.getDeltaMovement();
        player.discard();
        check(push.horizontalDistanceSqr() < 1.0E-8, "a mob whose sweep hit failed (i-frames) was pushed " + push);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_nan_damage_kills(GameTestHelper h) {
        Zombie z = zombie(h, 4, 2, 4);
        z.hurt(h.getLevel().damageSources().generic(), Float.NaN);
        check(!Float.isNaN(z.getHealth()) && z.getHealth() <= 0.0F, "NaN damage left health " + z.getHealth());
        h.succeed();
    }

    // ===== MV07 impulse context =====

    @GameTest(template = T)
    public static void player_impulse_cleared_when_landing_above(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setPos(at(h, 4, 5, 4));
        player.getAbilities().mayfly = false;
        player.currentImpulseImpactPos = player.position().subtract(0, 1, 0);
        player.setIgnoreFallDamageFromCurrentImpulse(true);
        player.causeFallDamage(6.0F, 1.0F, h.getLevel().damageSources().fall());
        Vec3 left = player.currentImpulseImpactPos;
        player.discard();
        check(left == null, "landing above the impact point kept the protection");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_explosion_keeps_wind_protection(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setPos(at(h, 4, 5, 4));
        Vec3 impact = player.position();
        player.currentImpulseImpactPos = impact;
        player.setIgnoreFallDamageFromCurrentImpulse(true);
        player.onExplosionHit(null);
        boolean ignoring = player.isIgnoringFallDamageFromCurrentImpulse();
        Vec3 pos = player.currentImpulseImpactPos;
        player.discard();
        check(ignoring && impact.equals(pos), "a non-wind-charge explosion cancelled the wind-charge fall protection");
        h.succeed();
    }

    // ===== TW03 crossbow, TW04 hoe =====

    @GameTest(template = T)
    public static void player_crossbow_loads_while_held(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.getInventory().add(new ItemStack(Items.ARROW, 4));
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        int duration = crossbow.getUseDuration(player);
        int charge = CrossbowItem.getChargeDuration(crossbow, player);
        crossbow.getItem().onUseTick(h.getLevel(), player, crossbow, duration - charge);
        player.discard();
        check(CrossbowItem.isCharged(crossbow), "the crossbow did not load at full charge while held");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_hoe_ignores_bottom_face(GameTestHelper h) {
        BlockPos dirt = new BlockPos(4, 3, 4);
        h.setBlock(dirt, Blocks.DIRT);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack hoe = new ItemStack(Items.IRON_HOE);
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        Vec3 hit = Vec3.atCenterOf(h.absolutePos(dirt)).add(0, -0.5, 0);
        InteractionResult result = hoe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, Direction.DOWN, h.absolutePos(dirt), false)));
        check(result == InteractionResult.PASS && h.getBlockState(dirt).is(Blocks.DIRT), "hoe tilled dirt from below: " + result);
        h.succeed();
    }

    // ===== TW08 / TW09 arrows =====

    @GameTest(template = T)
    public static void player_arrow_touches_blocks_on_its_path(GameTestHelper h) {
        h.setBlock(new BlockPos(6, 2, 4), Blocks.COBWEB);
        Arrow arrow = new Arrow(EntityType.ARROW, h.getLevel());
        Vec3 start = at(h, 4.6, 2.3, 4.5);
        arrow.setPos(start);
        arrow.xOld = start.x;
        arrow.yOld = start.y;
        arrow.zOld = start.z;
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(3.0, 0.0, 0.0);
        arrow.tick();
        Vec3 stuck = (Vec3) get(arrow, "stuckSpeedMultiplier");
        check(stuck.lengthSqr() > 1.0E-7, "an arrow that flew through a cobweb between two ticks never touched it (ended at +" + (arrow.getX() - start.x) + ")");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_arrow_rests_without_velocity(GameTestHelper h) {
        h.setBlock(new BlockPos(6, 2, 4), Blocks.STONE);
        Arrow arrow = new Arrow(EntityType.ARROW, h.getLevel());
        Vec3 start = at(h, 4.5, 2.5, 4.5);
        arrow.setPos(start);
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(2.0, 0.0, 0.0);
        arrow.tick();
        check((boolean) get(arrow, "inGround"), "arrow did not stick");
        check(arrow.getDeltaMovement().equals(Vec3.ZERO), "a stuck arrow keeps velocity " + arrow.getDeltaMovement());
        h.succeed();
    }

    // ===== UI02 bucket, UI03 firework, UI12 seagrass, UI14 named frames, UI16 honey stat, UI17 dispense =====

    @GameTest(template = T)
    public static void player_sneak_bucket_places_beside(GameTestHelper h) {
        BlockPos slab = new BlockPos(4, 2, 4);
        h.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        h.setBlock(slab, Blocks.OAK_SLAB);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        BlockPos abs = h.absolutePos(slab);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        ((net.minecraft.world.item.BucketItem) Items.WATER_BUCKET).emptyContents(player, h.getLevel(), abs, hit, new ItemStack(Items.WATER_BUCKET));
        check(!h.getBlockState(slab).getValue(net.minecraft.world.level.block.SlabBlock.WATERLOGGED), "a sneaking player waterlogged the slab");
        check(h.getBlockState(slab.above()).is(Blocks.WATER), "the water was not placed above the slab");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_firework_on_block_while_gliding(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.STONE);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.startFallFlying();
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        player.setItemInHand(InteractionHand.MAIN_HAND, rocket);
        BlockPos abs = h.absolutePos(new BlockPos(4, 1, 4));
        InteractionResult result = rocket.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
        check(result == InteractionResult.PASS, "a gliding player planted the rocket: " + result);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_seagrass_needs_water_above(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4);
        h.setBlock(new BlockPos(4, 1, 4), Blocks.SAND);
        h.setBlock(pos, Blocks.SEAGRASS);
        h.setBlock(pos.above(), Blocks.STONE);
        boolean valid = ((SeagrassBlock) Blocks.SEAGRASS).isValidBonemealTarget(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos));
        check(!valid, "seagrass under stone accepts bone meal");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_named_item_frame_keeps_name(GameTestHelper h) {
        BlockPos wall = new BlockPos(4, 2, 4);
        h.setBlock(wall, Blocks.STONE);
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack frame = new ItemStack(Items.ITEM_FRAME);
        frame.set(DataComponents.CUSTOM_NAME, Component.literal("Frame"));
        player.setItemInHand(InteractionHand.MAIN_HAND, frame);
        BlockPos abs = h.absolutePos(wall);
        frame.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0, -0.5), Direction.NORTH, abs, false)));
        List<ItemFrame> frames = h.getLevel().getEntitiesOfClass(ItemFrame.class, new net.minecraft.world.phys.AABB(abs).inflate(2));
        check(!frames.isEmpty() && frames.get(0).getCustomName() != null && frames.get(0).getCustomName().getString().equals("Frame"), "placed frame has no name");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_honey_counts_once(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        int before = player.getStats().getValue(Stats.ITEM_USED.get(Items.HONEY_BOTTLE));
        Items.HONEY_BOTTLE.finishUsingItem(new ItemStack(Items.HONEY_BOTTLE), h.getLevel(), player);
        int after = player.getStats().getValue(Stats.ITEM_USED.get(Items.HONEY_BOTTLE));
        player.discard();
        check(after - before == 1, "drinking honey counted " + (after - before) + " uses");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_dispensed_firework_centred(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(4, 2, 4));
        net.minecraft.core.dispenser.BlockSource source = new net.minecraft.core.dispenser.BlockSource(h.getLevel(), pos, Blocks.DISPENSER.defaultBlockState(), null);
        Vec3 out = (Vec3) call(net.minecraft.world.item.FireworkRocketItem.class, "getEntityPokingOutOfBlockPos", source, Direction.EAST);
        Vec3 c = Vec3.atCenterOf(pos);
        check(Math.abs(out.y - c.y) < 1.0E-9 && Math.abs(out.x - c.x - 0.5000099999997474) < 1.0E-9, "dispensed rocket starts at " + out.subtract(c));
        h.succeed();
    }

    // ===== EN03, EN06, EN10, EN11 =====

    @GameTest(template = T)
    public static void player_vanishing_destroyed_with_armor_stand(GameTestHelper h) {
        ArmorStand stand = h.spawn(EntityType.ARMOR_STAND, new Vec3(4.5, 2, 4.5));
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        Holder<Enchantment> vanishing = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.VANISHING_CURSE);
        helmet.enchant(vanishing, 1);
        stand.setItemSlot(EquipmentSlot.HEAD, helmet);
        stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        call(stand, "brokenByAnything", h.getLevel(), h.getLevel().damageSources().generic());
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, stand.getBoundingBox().inflate(3), e -> e.getItem().is(Items.IRON_HELMET));
        check(drops.isEmpty(), "a Curse of Vanishing helmet dropped from the armor stand");
        check(!h.getLevel().getEntitiesOfClass(ItemEntity.class, stand.getBoundingBox().inflate(3), e -> e.getItem().is(Items.IRON_BOOTS)).isEmpty(),
            "precondition: the plain boots did not drop either");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_unbreaking_normal_approximation(GameTestHelper h) {
        RemoveBinomial effect = new RemoveBinomial(LevelBasedValue.constant(0.5F));
        float kept = effect.process(1, RandomSource.create(42L), 1000.0F);
        double g = RandomSource.create(42L).nextGaussian();
        int drop = (int) Math.round(500.0 + g * Math.sqrt(250.0));
        check(kept == 1000.0F - drop, "Unbreaking on 1000 points kept " + kept + ", native " + (1000 - drop));
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_native_enchantment_types(GameTestHelper h) {
        check(BuiltInRegistries.ENCHANTMENT_LEVEL_BASED_VALUE_TYPE.containsKey(ResourceLocation.withDefaultNamespace("exponent")), "no minecraft:exponent");
        check(BuiltInRegistries.ENCHANTMENT_VALUE_EFFECT_TYPE.containsKey(ResourceLocation.withDefaultNamespace("exponential")), "no minecraft:exponential");
        check(BuiltInRegistries.TRIGGER_TYPES.containsKey(ResourceLocation.withDefaultNamespace("killed_by_arrow")), "no minecraft:killed_by_arrow");
        check(BuiltInRegistries.RECIPE_SERIALIZER.containsKey(ResourceLocation.withDefaultNamespace("crafting_dye")), "no minecraft:crafting_dye");
        float v = new NativeEnchantmentTypes.Exponent(LevelBasedValue.constant(2.0F), LevelBasedValue.perLevel(1.0F)).calculate(3);
        check(v == 8.0F, "exponent 2^3 = " + v);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_native_rarities(GameTestHelper h) {
        check(new ItemStack(Items.ELYTRA).getRarity() == Rarity.EPIC, "elytra not epic");
        check(new ItemStack(Items.ENCHANTED_BOOK).getRarity() == Rarity.RARE, "enchanted book not rare");
        check(new ItemStack(Items.GOLDEN_APPLE).getRarity() == Rarity.COMMON, "golden apple not common");
        check(!new ItemStack(Items.OMINOUS_BOTTLE).has(DataComponents.FOOD), "ominous bottle still has food");
        h.succeed();
    }

    // ===== ME01, ME04 =====

    @GameTest(template = T)
    public static void player_stew_durations(GameTestHelper h) {
        int ticks = ((FlowerBlock) Blocks.ALLIUM).getSuspiciousEffects().effects().get(0).duration();
        check(ticks == 60, "allium stew lasts " + ticks + ", native 60");
        int off = withSwitch(ParityConfig.NATIVE_STEW_DURATIONS, false, () -> ((FlowerBlock) Blocks.ALLIUM).getSuspiciousEffects().effects().get(0).duration());
        check(off == 80, "switch off: 1.21.1 80, got " + off);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_absorption_end_keeps_other_effects(GameTestHelper h) {
        Zombie z = zombie(h, 4, 2, 4);
        z.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 0));
        z.setAbsorptionAmount(0.0F);
        // Every lasting effect, so absorption is very unlikely to come last in the effect map's order.
        BuiltInRegistries.MOB_EFFECT.holders().forEach(e -> {
            if (!e.value().isInstantenous() && !e.is(MobEffects.ABSORPTION)) {
                z.addEffect(new MobEffectInstance(e, 100, 0));
            }
        });
        call(z, "tickEffects");
        check(!z.hasEffect(MobEffects.ABSORPTION), "absorption not removed");
        for (MobEffectInstance e : z.getActiveEffects()) {
            check(e.getDuration() == 99, e.getEffect().getRegisteredName() + " skipped its tick (" + e.getDuration() + ")");
        }
        h.succeed();
    }

    // ===== IP01 / IP07 anvil =====

    @GameTest(template = T)
    public static void player_anvil_rename_keeps_second_item(GameTestHelper h) {
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.experienceLevel = 30;
        AnvilMenu menu = new AnvilMenu(1, player.getInventory());
        menu.getSlot(0).set(new ItemStack(Items.IRON_SWORD));
        menu.getSlot(1).set(new ItemStack(Items.IRON_SWORD));
        menu.setItemName("Blade");
        menu.createResult();
        ItemStack result = menu.getSlot(2).getItem();
        check(!result.isEmpty(), "no rename result");
        call(menu, "onTake", player, result);
        check(!menu.getSlot(1).getItem().isEmpty(), "the rename ate the second sword");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_anvil_no_cost_for_nothing(GameTestHelper h) {
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        AnvilMenu menu = new AnvilMenu(1, player.getInventory());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.set(DataComponents.REPAIR_COST, 45);
        menu.getSlot(0).set(sword);
        menu.createResult();
        check(menu.getCost() == 0, "an untouched item shows cost " + menu.getCost());
        h.succeed();
    }

    // ===== IC03 ctrl+Q =====

    @GameTest(template = T)
    public static void player_ctrl_q_keeps_crafting(GameTestHelper h) {
        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setPos(at(h, 4, 2, 4));
        var menu = player.inventoryMenu;
        menu.getSlot(1).set(new ItemStack(Items.OAK_LOG, 2));
        menu.slotsChanged(menu.getCraftSlots());
        menu.clicked(0, 1, ClickType.THROW, player);
        int planks = h.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4), e -> e.getItem().is(Items.OAK_PLANKS))
            .stream().mapToInt(e -> e.getItem().getCount()).sum();
        player.discard();
        check(planks == 8, "Ctrl+Q threw " + planks + " planks, native keeps crafting: 8 (two logs, one per craft)");
        h.succeed();
    }

    // ===== data: tags, tiers, shears, levels, items =====

    @GameTest(template = T)
    public static void player_tool_tags_and_repair(GameTestHelper h) {
        check(Tiers.IRON.getRepairIngredient().test(new ItemStack(Items.IRON_INGOT)), "iron tools are not repaired with iron");
        check(new ItemStack(Items.IRON_INGOT).is(PlayerTags.IRON_TOOL_MATERIALS), "#iron_tool_materials is missing iron");
        check(new ItemStack(Items.RED_DYE).is(PlayerTags.DYES), "#dyes is missing red dye");
        check(Blocks.OAK_LEAVES.defaultBlockState().is(PlayerTags.SHEARS_EXTREME), "#shears_extreme_breaking_speed is missing leaves");
        check(new ItemStack(Items.SHEARS).getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()) == 15.0F, "shears on leaves not 15");
        boolean used = Items.SHEARS.mineBlock(new ItemStack(Items.SHEARS), h.getLevel(), Blocks.STONE.defaultBlockState(), h.absolutePos(BlockPos.ZERO),
            h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL));
        check(used, "shears on stone do not count as used");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_levels_saturate(GameTestHelper h) {
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.giveExperienceLevels(Integer.MAX_VALUE);
        player.giveExperienceLevels(Integer.MAX_VALUE);
        check(player.experienceLevel == Integer.MAX_VALUE, "levels wrapped to " + player.experienceLevel);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_item_entity_defaults_and_name(GameTestHelper h) {
        ItemEntity item = new ItemEntity(EntityType.ITEM, h.getLevel());
        CompoundTag tag = new CompoundTag();
        tag.put("Item", new ItemStack(Items.STONE).save(h.getLevel().registryAccess()));
        item.readAdditionalSaveData(tag);
        check((int) get(item, "health") == 5, "item loaded without Health has " + get(item, "health"));
        ItemStack banner = new ItemStack(Items.WHITE_BANNER);
        banner.set(DataComponents.ITEM_NAME, Component.literal("Ominous Banner"));
        item.setItem(banner);
        check(item.getName().getString().equals("Ominous Banner"), "item entity name " + item.getName().getString());
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_spawner_silk_touch_xp(GameTestHelper h) {
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        BlockDropsEvent event = new BlockDropsEvent(h.getLevel(), h.absolutePos(new BlockPos(4, 2, 4)), Blocks.SPAWNER.defaultBlockState(), null,
            new ArrayList<>(), null, pick);
        check(event.getDroppedExperience() >= 15, "silk-touch spawner drops " + event.getDroppedExperience() + " XP, native 15-43");
        h.succeed();
    }

    // ===== HX08 / HX09 items =====

    @GameTest(template = T)
    public static void player_wind_charge_ignores_items(GameTestHelper h) {
        ItemEntity item = h.spawn(EntityType.ITEM, new Vec3(4, 2, 4));
        item.setItem(new ItemStack(Items.STONE));
        WindCharge charge = new WindCharge(EntityType.WIND_CHARGE, h.getLevel());
        charge.setPos(at(h, 4, 2, 4.5));
        Explosion explosion = new Explosion(h.getLevel(), charge, item.getX(), item.getY(), item.getZ(), 1.2F, false, Explosion.BlockInteraction.TRIGGER_BLOCK);
        check(item.ignoreExplosion(explosion), "a wind charge pushes items");
        h.succeed();
    }

    @GameTest(template = T, timeoutTicks = 60)
    public static void player_item_on_cactus_burns_every_tick(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 0, 4), Blocks.STONE);
        h.setBlock(new BlockPos(4, 1, 4), Blocks.SAND);
        h.setBlock(new BlockPos(4, 2, 4), Blocks.CACTUS);
        ItemEntity item = h.spawn(EntityType.ITEM, new Vec3(4.5, 3.0, 4.5));
        item.setItem(new ItemStack(Items.STONE));
        item.setDeltaMovement(Vec3.ZERO);
        h.runAfterDelay(13, () -> {
            check(item.isRemoved(), "an item resting on cactus survived 13 ticks (1.21.1 applies the cactus every 4th tick): health "
                + get(item, "health") + ", onGround " + item.onGround() + ", y " + (item.getY() - h.absoluteVec(Vec3.ZERO).y));
            h.succeed();
        });
    }

    // ===== more data and behaviour checks =====

    @GameTest(template = T)
    public static void player_potion_custom_name(GameTestHelper h) {
        com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(
            "{\"custom_effects\":[{\"id\":\"minecraft:luck\",\"duration\":100}],\"custom_name\":\"luck\"}").getAsJsonObject();
        PotionContents contents = PotionContents.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), json).getOrThrow();
        ItemStack potion = new ItemStack(Items.POTION);
        potion.set(DataComponents.POTION_CONTENTS, contents);
        check(potion.getDescriptionId().equals("item.minecraft.potion.effect.luck"), "potion with custom_name luck is named " + potion.getDescriptionId());
        com.google.gson.JsonElement out = PotionContents.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, contents).getOrThrow();
        check(out.toString().contains("custom_name"), "custom_name not written back: " + out);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_native_recipe_book_recipes(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        for (String id : List.of("red_shulker_box", "leather_helmet_dyed", "tipped_arrow", "suspicious_stew_from_allium", "map_cloning")) {
            var holder = recipes.byKey(ResourceLocation.withDefaultNamespace(id));
            check(holder.isPresent() && !holder.get().value().isSpecial(), "no native recipe-book recipe " + id);
        }
        check(recipes.byKey(ResourceLocation.withDefaultNamespace("shulker_box_coloring")).isEmpty(), "the special shulker recipe is still loaded");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_native_data_tags(GameTestHelper h) {
        check(h.getLevel().damageSources().cactus().is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD), "cactus is not in #bypasses_shield");
        check(new ItemStack(Items.DIAMOND_SWORD).is(net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("enchantable/melee_weapon"))),
            "#enchantable/melee_weapon is missing swords");
        Holder<Enchantment> soulSpeed = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SOUL_SPEED);
        int effects = soulSpeed.value().getEffects(net.minecraft.world.item.enchantment.EnchantmentEffectComponents.LOCATION_CHANGED).size();
        check(effects == 2, "Soul Speed has " + effects + " location effects, native 2 (speed and efficiency together, then durability)");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_carve_pumpkin_loot_table(GameTestHelper h) {
        List<ItemStack> drops = new ArrayList<>();
        boolean found = com.coolfreeze23.vbparity.vblocks.BlockInteractLoot.drop(h.getLevel(), com.coolfreeze23.vbparity.vblocks.BlockInteractLoot.CARVE_PUMPKIN,
            Blocks.PUMPKIN.defaultBlockState(), null, new ItemStack(Items.SHEARS), (level, stack) -> drops.add(stack));
        check(found && drops.size() == 1 && drops.get(0).is(Items.PUMPKIN_SEEDS) && drops.get(0).getCount() == 4, "carve/pumpkin gave " + drops);
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_flying_ignores_bubble_columns(GameTestHelper h) {
        Player player = h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.setDeltaMovement(Vec3.ZERO);
        player.onAboveBubbleCol(false);
        player.onInsideBubbleColumn(true);
        check(player.getDeltaMovement().equals(Vec3.ZERO), "a flying player was moved by a bubble column: " + player.getDeltaMovement());
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_block_entity_data_id_checked(GameTestHelper h) {
        BlockPos pos = new BlockPos(4, 2, 4);
        h.setBlock(pos, Blocks.CHEST);
        ItemStack chest = new ItemStack(Items.CHEST);
        CompoundTag data = new CompoundTag();
        data.putString("CustomName", "\"Wrong\"");
        net.minecraft.world.item.BlockItem.setBlockEntityData(chest, net.minecraft.world.level.block.entity.BlockEntityType.FURNACE, data);
        net.minecraft.world.item.BlockItem.updateCustomBlockEntityTag(h.getLevel(), null, h.absolutePos(pos), chest);
        var be = (net.minecraft.world.level.block.entity.ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
        check(be.getCustomName() == null, "furnace data was loaded into a chest");
        h.succeed();
    }

    @GameTest(template = T)
    public static void player_trident_bounce_turns_around(GameTestHelper h) {
        Zombie target = zombie(h, 4.5, 2, 6.5);
        net.minecraft.world.entity.projectile.ThrownTrident trident = new net.minecraft.world.entity.projectile.ThrownTrident(h.getLevel(), 4.5, 3, 4.5, new ItemStack(Items.TRIDENT));
        trident.setYRot(0.0F);
        trident.setDeltaMovement(0, 0, 1.0);
        call(trident, "onHitEntity", new net.minecraft.world.phys.EntityHitResult(target));
        float turn = trident.getYRot();
        check(turn >= 170.0F && turn <= 190.0F, "a trident bouncing off a mob turned " + turn + " degrees, native 170-190");
        h.succeed();
    }
}
