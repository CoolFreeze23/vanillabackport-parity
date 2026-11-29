package com.coolfreeze23.vbparity.animals.mount;

import static com.coolfreeze23.vbparity.animals.AnimalsTest.call;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.check;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.get;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.run;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.set;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.with;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.goat.GoatAi;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native mounts: rider fall damage, skeleton horses, goats, striders and trader llamas (vanilla/animals). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class AnimalsMountGameTests {
    private static final String T = "flora_empty";

    private static <E extends Mob> E still(GameTestHelper helper, EntityType<E> type, BlockPos pos) {
        E mob = helper.spawn(type, pos);
        mob.setNoAi(true);
        return mob;
    }

    /** PAS-BE-02: a rider takes its own fall damage (10 blocks: 7 natively, the horse 2 in 1.21.1). */
    @GameTest(template = T)
    public static void animals_mount_rider_fall_damage(GameTestHelper helper) {
        for (EntityType<? extends Mob> type : List.<EntityType<? extends Mob>>of(EntityType.HORSE, EntityType.LLAMA)) {
            for (boolean on : new boolean[] {true, false}) {
                run(ParityConfig.NATIVE_MOUNT_FALL_DAMAGE, on, () -> {
                    Mob mount = still(helper, type, new BlockPos(5, 2, 5));
                    Zombie rider = still(helper, EntityType.ZOMBIE, new BlockPos(5, 4, 5));
                    rider.startRiding(mount, true);
                    float before = rider.getHealth();
                    mount.causeFallDamage(10.0F, 1.0F, helper.getLevel().damageSources().fall());
                    float lost = before - rider.getHealth();
                    check(Math.abs(lost - (on ? 7.0F : 2.0F)) < 1.0E-4F, type + " rider lost " + lost + " (switch " + on + ")");
                    rider.discard();
                    mount.discard();
                });
            }
        }
        helper.succeed();
    }

    /** PAS-BE-05, 06, 16: skeleton horses never panic, persistent trap horses stay, foals never grow. */
    @GameTest(template = T)
    public static void animals_mount_skeleton_horse(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_SKELETON_HORSE, on, () -> {
                SkeletonHorse horse = helper.spawn(EntityType.SKELETON_HORSE, new BlockPos(4, 2, 4));
                boolean panics = horse.goalSelector.getAvailableGoals().stream().map(WrappedGoal::getGoal).anyMatch(g -> g instanceof PanicGoal);
                check(panics != on, "skeleton horse panic goal " + panics + " (switch " + on + ")");

                horse.setTrap(true);
                horse.setPersistenceRequired();
                set(horse, SkeletonHorse.class, "trapTime", 18000);
                horse.aiStep();
                check(horse.isRemoved() != on, "persistent trap horse removed=" + horse.isRemoved() + " (switch " + on + ")");
                horse.discard();

                run(ParityConfig.GOLDEN_DANDELION, false, () -> {
                    SkeletonHorse foal = still(helper, EntityType.SKELETON_HORSE, new BlockPos(9, 2, 9));
                    foal.setAge(-1);
                    foal.aiStep();
                    check(foal.isBaby() == on, "foal still a baby=" + foal.isBaby() + " (switch " + on + ")");
                    foal.discard();
                });
            });
        }
        helper.succeed();
    }

    /** PAS-BE-07: with mobGriefing off, goats do not pick armour stands as ram targets. */
    @GameTest(template = T)
    public static void animals_mount_goat_ram_armor_stand(GameTestHelper helper) {
        Goat goat = still(helper, EntityType.GOAT, new BlockPos(4, 2, 4));
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(7, 2, 4));
        TargetingConditions conditions = (TargetingConditions) get(null, GoatAi.class, "RAM_TARGET_CONDITIONS");
        GameRules.BooleanValue griefing = helper.getLevel().getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
        boolean previous = griefing.get();
        try {
            griefing.set(false, helper.getLevel().getServer());
            boolean on = with(ParityConfig.NATIVE_GOAT_RAM_GRIEFING, true, () -> conditions.test(goat, stand));
            boolean off = with(ParityConfig.NATIVE_GOAT_RAM_GRIEFING, false, () -> conditions.test(goat, stand));
            check(!on && off, "armour stand targetable without mobGriefing: native " + on + ", 1.21.1 " + off);
            griefing.set(true, helper.getLevel().getServer());
            check(with(ParityConfig.NATIVE_GOAT_RAM_GRIEFING, true, () -> conditions.test(goat, stand)), "targetable with mobGriefing");
        } finally {
            griefing.set(previous, helper.getLevel().getServer());
        }
        goat.discard();
        stand.discard();
        helper.succeed();
    }

    /** PAS-BE-14: a kid keeps its horn flags and can not drop a horn. */
    @GameTest(template = T)
    public static void animals_mount_goat_kid_horns(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_GOAT_HORNS, on, () -> {
                Goat goat = still(helper, EntityType.GOAT, new BlockPos(4, 2, 4));
                check(goat.hasLeftHorn() && goat.hasRightHorn(), "adult has horns");
                goat.setAge(-24000);
                check(goat.hasLeftHorn() == on, "kid left horn " + goat.hasLeftHorn() + " (switch " + on + ")");
                if (on) {
                    check(!goat.dropHorn(), "a kid can not drop a horn");
                    check(goat.hasLeftHorn() && goat.hasRightHorn(), "kid keeps both horns");
                }
                goat.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-BE-09: a baby strider riding a warm strider is warm. */
    @GameTest(template = T)
    public static void animals_mount_strider_warmth(GameTestHelper helper) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                helper.setBlock(x, 0, z, Blocks.STONE);
            }
        }
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_STRIDER_WARMTH, on, () -> {
                Strider adult = helper.spawn(EntityType.STRIDER, new BlockPos(6, 1, 6));
                adult.setSuffocating(false);
                Strider baby = helper.spawn(EntityType.STRIDER, new BlockPos(6, 3, 6));
                baby.setBaby(true);
                baby.startRiding(adult, true);
                baby.tick();
                check(baby.isSuffocating() != on, "baby on a warm strider cold=" + baby.isSuffocating() + " (switch " + on + ")");
                baby.discard();
                adult.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-RD-05 and PAS-RD-06: zombie/illager targets; bred and persistent trader llamas stay. */
    @GameTest(template = T)
    public static void animals_mount_trader_llama(GameTestHelper helper) {
        int[] targets = new int[2];
        int i = 0;
        for (boolean on : new boolean[] {true, false}) {
            int idx = i++;
            run(ParityConfig.NATIVE_TRADER_LLAMA_TARGETS, on, () -> {
                TraderLlama llama = still(helper, EntityType.TRADER_LLAMA, new BlockPos(4, 2, 4));
                targets[idx] = (int) llama.targetSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof NearestAttackableTargetGoal<?>).count();
                llama.discard();
            });
            run(ParityConfig.NATIVE_TRADER_LLAMA_PERSISTENCE, on, () -> {
                TraderLlama llama = still(helper, EntityType.TRADER_LLAMA, new BlockPos(8, 2, 8));
                Llama baby = (Llama) call(llama, TraderLlama.class, "makeNewLlama", new Class<?>[0]);
                check(baby.isPersistenceRequired() == on, "bred trader llama persistent=" + baby.isPersistenceRequired() + " (switch " + on + ")");
                llama.setPersistenceRequired();
                boolean canDespawn = (Boolean) call(llama, TraderLlama.class, "canDespawn", new Class<?>[0]);
                check(canDespawn != on, "persistent trader llama canDespawn=" + canDespawn + " (switch " + on + ")");
                llama.discard();
            });
        }
        check(targets[0] == targets[1] + 2, "native adds two target goals: " + targets[0] + " vs " + targets[1]);
        helper.succeed();
    }
}
