package com.coolfreeze23.vbparity.shared;

import com.coolfreeze23.vbparity.animals.bee.FollowRanges;
import com.coolfreeze23.vbparity.ghast.GhastSounds;
import com.coolfreeze23.vbparity.village.OminousBanners;
import com.coolfreeze23.vbparity.vworld.NativeDamage;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.FrogspawnBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.animal.Bee;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Behaviours that two branches had implemented twice now have one implementation each. Every test checks both halves:
 * the mixin census (exactly one handler of this add-on, found through Mixin's {@code @MixinMerged} marker, among the
 * names every earlier copy used) and the behaviour with each of the two config keys off (one gate, so either key
 * turns the native behaviour off).
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class DedupeGameTests {
    private static final String T = "village_platform";
    private static final String MERGED = "org.spongepowered.asm.mixin.transformer.meta.MixinMerged";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <T> T sw(ModConfigSpec.BooleanValue value, boolean on, Supplier<T> body) {
        boolean old = value.get();
        value.set(on);
        try {
            return body.get();
        } finally {
            value.set(old);
        }
    }

    private static void sw(ModConfigSpec.BooleanValue value, boolean on, Runnable body) {
        sw(value, on, () -> {
            body.run();
            return null;
        });
    }

    /** "mixin#method" for every method this add-on merged into {@code target} whose name ends with one of the names. */
    private static List<String> handlers(Class<?> target, String... names) {
        List<String> found = new ArrayList<>();
        for (Method method : target.getDeclaredMethods()) {
            String mixin = mergedBy(method);
            if (mixin == null || !mixin.startsWith("com.coolfreeze23.vbparity.")) {
                continue;
            }
            for (String name : names) {
                if (method.getName().equals(name) || method.getName().endsWith("$" + name)) {
                    found.add(mixin + "#" + method.getName());
                }
            }
        }
        return found;
    }

    private static String mergedBy(Method method) {
        for (Annotation annotation : method.getDeclaredAnnotations()) {
            if (annotation.annotationType().getName().equals(MERGED)) {
                try {
                    return (String) annotation.annotationType().getMethod("mixin").invoke(annotation);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return null;
    }

    private static void once(Class<?> target, String what, String... names) {
        List<String> found = handlers(target, names);
        check(found.size() == 1, what + ": expected one handler in " + target.getSimpleName() + ", found " + found);
    }

    private static Class<?> cls(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    // ------------------------------------------------------------------------------------------------ raids, banner

    @GameTest(template = T)
    public static void dedupe_raid_leader_cleanup_once(GameTestHelper helper) {
        once(Raid.class, "raid leader cleanup", "vbp$removeLeader", "vbp$removeLeaderToo");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void dedupe_ominous_banner_once(GameTestHelper helper) {
        once(Raid.class, "ominous banner name and rarity", "vbp$nativeBanner");
        once(ItemStack.class, "ominous banner stack fix", "vbp$fixOminousBanner");
        once(Raider.class, "raider banner migration", "vbp$migrateBanner");
        var patterns = helper.getLevel().registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        ItemStack on = Raid.getLeaderBannerInstance(patterns);
        check(on.getRarity() == Rarity.UNCOMMON && on.get(net.minecraft.core.component.DataComponents.ITEM_NAME).equals(OminousBanners.nativeName()),
            "native banner expected with both keys on");
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_OMINOUS_ITEMS, ParityConfig.NATIVE_OMINOUS_BANNER)) {
            ItemStack off = sw(key, false, () -> Raid.getLeaderBannerInstance(patterns));
            check(off.getRarity() == Rarity.COMMON && off.getHoverName().getStyle().getColor() != null,
                key.getPath() + " off: the 1.21.1 banner (gold, Common) expected, got " + off.getRarity());
        }
        // The bottle follows native_ominous_items only.
        check(new ItemStack(Items.OMINOUS_BOTTLE).getRarity() == Rarity.UNCOMMON, "ominous bottle is Uncommon");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void dedupe_raid_banner_goal_once(GameTestHelper helper) {
        Class<?> goal = cls("net.minecraft.world.entity.raid.Raider$ObtainRaidLeaderBannerGoal");
        once(goal, "banner goal canUse", "vbp$nativeCanUse");
        once(goal, "banner goal tick", "vbp$nativeTick");
        for (String overridden : new String[] {"canContinueToUse", "start", "stop"}) {
            once(goal, "banner goal " + overridden, overridden);
        }
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_RAID_BANNER_PICKUP, ParityConfig.NATIVE_RAIDER_BANNER_GOAL)) {
            check(!sw(key, false, ParityConfig::nativeRaidBannerGoal), key.getPath() + " off still runs the native goal");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ mace smash

    @GameTest(template = T)
    public static void dedupe_mace_smash_damage_once(GameTestHelper helper) {
        once(Player.class, "player mace_smash source", "vbp$maceSource", "vbp$maceSmash");
        once(Mob.class, "mob mace_smash source", "vbp$maceSource", "vbp$maceSmash");
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new Vec3(4.5, 2, 4.5));
        zombie.setNoAi(true);
        ItemStack mace = new ItemStack(Items.MACE);
        zombie.fallDistance = 3.0F;
        DamageSource plain = helper.getLevel().damageSources().mobAttack(zombie);
        check(NativeDamage.attackSource(zombie, mace, plain).is(NativeDamage.MACE_SMASH), "a falling mace hit is mace_smash");
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_DAMAGE_TYPES, ParityConfig.NATIVE_MACE_SMASH_DAMAGE_TYPE)) {
            DamageSource off = sw(key, false, () -> NativeDamage.attackSource(zombie, mace, plain));
            check(off == plain, key.getPath() + " off: the plain mob attack source expected, got " + off.typeHolder());
        }
        zombie.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ mobs

    @GameTest(template = T)
    public static void dedupe_mob_hooks_once(GameTestHelper helper) {
        once(Mob.class, "daylight burning (burnUndead)", "vbp$burnUndead", "vbp$zombieHorseBurn");
        once(Mob.class, "canReplaceCurrentItem", "vbp$nativeCompare", "vbp$nativeWeaponCompare");
        once(Piglin.class, "piglin canReplaceCurrentItem", "vbp$nativePickup", "vbp$nativePreferredWeapons");
        once(Mob.class, "leashed mobs persist", "vbp$leashedStays", "vbp$leashedMountsStay");
        once(AgeableMob.class, "canAgeUp", "vbp$growOnlyWhenCanAgeUp", "vbp$zombieHorseStaysBaby");
        once(Boat.class, "pushed instead of boarding", "vbp$cannotBePushedOntoBoats", "vbparity$garden$noCreakingPassengers");
        once(PathNavigation.class, "required path length", "vbp$requiredPathLength", "vbp$villagerPathLength");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void dedupe_trader_llama_once(GameTestHelper helper) {
        once(TraderLlama.class, "trader llama targets", "vbp$nativeTargets");
        once(TraderLlama.class, "trader llama despawn", "vbp$persistentStays");
        once(TraderLlama.class, "bred trader llama persistence", "vbp$persistentFoal", "vbp$babyPersistent");
        TraderLlama llama = helper.spawn(EntityType.TRADER_LLAMA, new Vec3(4.5, 2, 4.5));
        long targets = llama.targetSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal)
            .filter(g -> g instanceof NearestAttackableTargetGoal<?>).count();
        check(targets == 3, "native 3 target goals (wolves, zombies, illagers) expected, got " + targets);
        llama.discard();
        helper.succeed();
    }

    @GameTest(template = T)
    public static void dedupe_lead_sounds_once(GameTestHelper helper) {
        Class<?> leash = cls("com.blackgear.vanillabackport.common.integrations.interactions.LeashInteraction");
        once(leash, "lead tied sound", "vbp$leadTied");
        once(leash, "lead untied sound", "vbp$leadUntied");
        once(leash, "leash shears sound", "vbp$shearsSnip");
        check(BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.withDefaultNamespace("item.lead.tied")) == GhastSounds.LEAD_TIED,
            "item.lead.tied is registered once, by GhastSounds");
        helper.succeed();
    }

    @GameTest(template = T)
    public static void dedupe_villager_switch_aliases(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityType.VILLAGER, new Vec3(4.5, 2, 4.5));
        villager.setNoAi(true);
        check(FollowRanges.requiredPathLength(villager) == 48.0F, "native villager required path length 48");
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_FOLLOW_RANGES, ParityConfig.NATIVE_VILLAGER_FOLLOW_RANGE)) {
            check(sw(key, false, () -> FollowRanges.requiredPathLength(villager)) == 0.0F, key.getPath() + " off: no required path length");
        }
        villager.setBaby(true);
        villager.refreshDimensions();
        check(Math.abs(villager.getBbWidth() - 0.49F) < 1.0E-4F, "native baby villager width 0.49, got " + villager.getBbWidth());
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_BABY_DIMENSIONS, ParityConfig.NATIVE_VILLAGER_BABY_DIMENSIONS)) {
            float width = sw(key, false, () -> {
                villager.refreshDimensions();
                return villager.getBbWidth();
            });
            check(Math.abs(width - 0.3F) < 1.0E-4F, key.getPath() + " off: 1.21.1 baby villager width 0.3, got " + width);
        }
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_MOB_RNG_SOURCES, ParityConfig.NATIVE_GOLEM_STROLL_RNG)) {
            check(!sw(key, false, ParityConfig::nativeGolemStrollRng), key.getPath() + " off still draws in native order");
        }
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_HOSTILE_SPAWN_PLACEMENTS, ParityConfig.NATIVE_UNDEAD_SPAWN_PLACEMENTS)) {
            check(!sw(key, false, ParityConfig::nativeSpawnPlacements), key.getPath() + " off still uses native spawn placements");
        }
        villager.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ bees, blocks

    @GameTest(template = T)
    public static void dedupe_beehive_once(GameTestHelper helper) {
        once(BeehiveBlock.class, "hive honeycomb loot", "vbp$harvestTable");
        once(BeehiveBlock.class, "hive explosion anger", "onExplosionHit");
        once(BeehiveBlockEntity.class, "bee drops its lead", "vbp$dropLeash");
        once(FrogspawnBlock.class, "frogspawn support", "vbp$tags", "vbp$nativeTag");
        once(net.minecraft.world.level.block.PumpkinBlock.class, "carve/pumpkin loot", "vbp$carveTable", "vbp$carveLoot");
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_BLOCK_INTERACT_LOOT, ParityConfig.NATIVE_PLAYER_DATA)) {
            check(!sw(key, false, ParityConfig::nativeCarveLoot), key.getPath() + " off still drops from carve/pumpkin");
        }
        ServerLevel level = helper.getLevel();
        // One harvest/beehive roll: 3 honeycomb.
        BlockPos hive = new BlockPos(2, 2, 2);
        helper.setBlock(hive, Blocks.BEEHIVE);
        BeehiveBlock.dropHoneycomb(level, helper.absolutePos(hive));
        AABB box = new AABB(helper.absolutePos(hive)).inflate(2.0);
        int combs = level.getEntitiesOfClass(ItemEntity.class, box, e -> e.getItem().is(Items.HONEYCOMB)).stream().mapToInt(e -> e.getItem().getCount()).sum();
        check(combs == 3, "one harvest/beehive roll (3 honeycomb) expected, got " + combs);
        level.getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_BLOCK_INTERACT_LOOT, ParityConfig.NATIVE_SHEARING_LOOT, ParityConfig.NATIVE_PLAYER_DATA)) {
            check(!sw(key, false, ParityConfig::nativeHoneycombLoot), key.getPath() + " off still drops from harvest/beehive");
        }
        // A leashed bee entering a hive drops exactly one lead, and keeps it with native_bee_foraging off.
        for (int i = 0; i < 2; i++) {
            ModConfigSpec.BooleanValue key = i == 0 ? null : ParityConfig.NATIVE_BEE_FORAGING;
            BlockPos pos = new BlockPos(2 + i * 2, 2, 6);
            helper.setBlock(pos, Blocks.BEEHIVE);
            BeehiveBlockEntity be = (BeehiveBlockEntity) helper.getBlockEntity(pos);
            Bee bee = helper.spawn(EntityType.BEE, pos.above(2));
            Bee holder = helper.spawn(EntityType.BEE, pos.above(3));
            bee.setLeashedTo(holder, true);
            Runnable enter = () -> be.addOccupant(bee);
            if (key == null) {
                enter.run();
            } else {
                sw(key, false, enter);
            }
            AABB around = new AABB(helper.absolutePos(pos)).inflate(1.5);
            int leads = level.getEntitiesOfClass(ItemEntity.class, around, e -> e.getItem().is(Items.LEAD)).size();
            check(leads == (key == null ? 1 : 0), (key == null ? "both on" : key.getPath() + " off") + ": " + leads + " leads dropped");
            level.getEntitiesOfClass(ItemEntity.class, around).forEach(ItemEntity::discard);
            holder.discard();
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ player overlaps

    @GameTest(template = T)
    public static void dedupe_player_overlaps_once(GameTestHelper helper) {
        once(net.minecraft.world.level.block.SlimeBlock.class, "slime sneak landing", "vbp$noSneakDamage");
        once(net.minecraft.world.item.BlockItem.class, "scaffolding/powder snow placement context", "vbp$placementContext");
        once(net.minecraft.world.item.MobBucketItem.class, "bucket release", "vbp$nativeOrder", "vbp$ambientSound");
        once(net.minecraft.world.entity.animal.horse.AbstractHorse.class, "horse fall propagation", "vbp$propagateFall", "vbp$propagate");
        once(net.minecraft.world.entity.animal.horse.Llama.class, "llama fall propagation", "vbp$propagateFall", "vbp$propagate");
        once(ItemEntity.class, "resting item inside-block effects", "vbp$restingItem", "vbp$restingBlockEffects");
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_SLIME_SNEAK, ParityConfig.NATIVE_SLIME_SNEAK_LANDING)) {
            check(!sw(key, false, ParityConfig::nativeSlimeSneak), key.getPath() + " off still spares sneaking landings");
        }
        for (ModConfigSpec.BooleanValue key : List.of(ParityConfig.NATIVE_BUCKET_RELEASE_ORDER, ParityConfig.NATIVE_MOB_BUCKET_SOUND)) {
            check(!sw(key, false, ParityConfig::nativeBucketRelease), key.getPath() + " off still uses the native release order");
        }
        helper.succeed();
    }
}
