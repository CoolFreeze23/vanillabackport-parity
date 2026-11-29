package com.coolfreeze23.vbparity.animals.tame;

import static com.coolfreeze23.vbparity.animals.AnimalsTest.call;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.check;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.get;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.run;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.set;
import static com.coolfreeze23.vbparity.animals.AnimalsTest.with;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native neutral-mob anger, pet alliance/teams/owners, fox, polar bear, wolf armour, parrots (vanilla/animals). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class AnimalsTameGameTests {
    private static final String T = "flora_empty";

    private static <E extends Mob> E still(GameTestHelper helper, EntityType<E> type, BlockPos pos) {
        E mob = helper.spawn(type, pos);
        mob.setNoAi(true);
        return mob;
    }

    /** PAS-TN-01 (a): a golem fighting a mob keeps refreshing its anger; 1.21.1 lets it run out mid-fight. */
    @GameTest(template = T)
    public static void animals_tame_anger_refreshes_in_fight(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_NEUTRAL_ANGER, on, () -> {
                IronGolem golem = still(helper, EntityType.IRON_GOLEM, new BlockPos(4, 2, 4));
                Zombie zombie = still(helper, EntityType.ZOMBIE, new BlockPos(9, 2, 9));
                golem.setTarget(zombie);
                golem.setPersistentAngerTarget(zombie.getUUID());
                golem.setRemainingPersistentAngerTime(5);
                for (int i = 0; i < 10; i++) {
                    golem.aiStep();
                }
                boolean fighting = golem.getTarget() == zombie && golem.getRemainingPersistentAngerTime() >= 400;
                check(fighting == on, "golem still angry at the zombie=" + fighting + " remaining " + golem.getRemainingPersistentAngerTime() + " (switch " + on + ")");
                golem.discard();
                zombie.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-TN-01 (b): a player in creative is forgiven at once. */
    @GameTest(template = T)
    public static void animals_tame_anger_forgives_creative(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.CREATIVE);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_NEUTRAL_ANGER, on, () -> {
                Wolf wolf = helper.spawn(EntityType.WOLF, new BlockPos(4, 2, 4));
                wolf.setPersistentAngerTarget(player.getUUID());
                wolf.setRemainingPersistentAngerTime(200);
                wolf.aiStep();
                check((wolf.getPersistentAngerTarget() == null) == on, "creative player forgiven=" + (wolf.getPersistentAngerTarget() == null) + " (switch " + on + ")");
                wolf.discard();
            });
        }
        player.discard();
        helper.succeed();
    }

    /** PAS-TN-11: anger saves the native keys too, and a save with only native keys loads. */
    @GameTest(template = T)
    public static void animals_tame_anger_nbt_keys(GameTestHelper helper) {
        UUID target = UUID.randomUUID();
        run(ParityConfig.NATIVE_MOB_DATA, true, () -> {
            Bee bee = still(helper, EntityType.BEE, new BlockPos(3, 2, 3));
            bee.setPersistentAngerTarget(target);
            bee.setRemainingPersistentAngerTime(300);
            CompoundTag saved = bee.saveWithoutId(new CompoundTag());
            check(saved.contains("anger_end_time") && saved.hasUUID("angry_at") && saved.contains("AngerTime"), "both key sets written");
            CompoundTag nativeOnly = saved.copy();
            nativeOnly.remove("AngerTime");
            nativeOnly.remove("AngryAt");
            nativeOnly.putLong("anger_end_time", helper.getLevel().getGameTime() + 150L);
            Bee loaded = still(helper, EntityType.BEE, new BlockPos(5, 2, 5));
            loaded.load(nativeOnly);
            check(target.equals(loaded.getPersistentAngerTarget()), "angry_at loaded");
            check(Math.abs(loaded.getRemainingPersistentAngerTime() - 150) <= 1, "anger_end_time loaded: " + loaded.getRemainingPersistentAngerTime());
            bee.discard();
            loaded.discard();
        });
        run(ParityConfig.NATIVE_MOB_DATA, false, () -> {
            Bee bee = still(helper, EntityType.BEE, new BlockPos(3, 2, 3));
            bee.setRemainingPersistentAngerTime(300);
            check(!bee.saveWithoutId(new CompoundTag()).contains("anger_end_time"), "1.21.1 keys only with the switch off");
            bee.discard();
        });
        helper.succeed();
    }

    /** PAS-TN-02 / PAS-BE-10: a player is allied to their own pet and to the allay that likes them. */
    @GameTest(template = T)
    public static void animals_tame_owner_allied_to_pet(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Wolf wolf = still(helper, EntityType.WOLF, new BlockPos(3, 2, 3));
        wolf.tame(player);
        Allay allay = still(helper, EntityType.ALLAY, new BlockPos(6, 2, 6));
        allay.getBrain().setMemory(MemoryModuleType.LIKED_PLAYER, player.getUUID());
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_PET_ALLIANCE, on, () -> {
                check(player.isAlliedTo(wolf) == on, "player allied to own wolf (switch " + on + ")");
                check(player.isAlliedTo(allay) == on, "player allied to liking allay (switch " + on + ")");
            });
        }
        wolf.discard();
        allay.discard();
        helper.succeed();
    }

    /** PAS-TN-08: a pet on its own team keeps it. */
    @GameTest(template = T)
    public static void animals_tame_pet_own_team(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Scoreboard board = helper.getLevel().getScoreboard();
        PlayerTeam blue = board.getPlayerTeam("vbp_animals_blue") != null ? board.getPlayerTeam("vbp_animals_blue") : board.addPlayerTeam("vbp_animals_blue");
        PlayerTeam red = board.getPlayerTeam("vbp_animals_red") != null ? board.getPlayerTeam("vbp_animals_red") : board.addPlayerTeam("vbp_animals_red");
        board.addPlayerToTeam(player.getScoreboardName(), blue);
        Wolf wolf = still(helper, EntityType.WOLF, new BlockPos(3, 2, 3));
        wolf.tame(player);
        board.addPlayerToTeam(wolf.getScoreboardName(), red);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_PET_ALLIANCE, on, () -> {
                PlayerTeam team = wolf.getTeam();
                check(team == (on ? red : blue), "wolf team " + (team == null ? null : team.getName()) + " (switch " + on + ")");
            });
        }
        board.removePlayerFromTeam(wolf.getScoreboardName());
        board.removePlayerFromTeam(player.getScoreboardName());
        wolf.discard();
        player.discard();
        helper.succeed();
    }

    /** PAS-TN-07: the owner is found beyond the players of the pet's own level. */
    @GameTest(template = T)
    public static void animals_tame_owner_lookup(GameTestHelper helper) {
        Pig owner = still(helper, EntityType.PIG, new BlockPos(8, 2, 8));
        Wolf wolf = still(helper, EntityType.WOLF, new BlockPos(3, 2, 3));
        wolf.setTame(true, false);
        wolf.setOwnerUUID(owner.getUUID());
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_PET_OWNER_LOOKUP, on, () -> check((wolf.getOwner() == owner) == on, "non-player owner found (switch " + on + ")"));
        }
        wolf.discard();
        owner.discard();
        helper.succeed();
    }

    /** PAS-TN-12: no Owner key untames; an untamed pet ordered to sit sits. */
    @GameTest(template = T)
    public static void animals_tame_owner_removed(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_MOB_DATA, on, () -> {
                Wolf wolf = still(helper, EntityType.WOLF, new BlockPos(3, 2, 3));
                wolf.tame(player);
                CompoundTag tag = wolf.saveWithoutId(new CompoundTag());
                tag.remove("Owner");
                tag.putBoolean("Sitting", true);
                wolf.load(tag);
                check(wolf.isTame() != on, "tame after removing Owner=" + wolf.isTame() + " (switch " + on + ")");
                wolf.setOnGround(true);
                SitWhenOrderedToGoal sit = null;
                for (WrappedGoal g : wolf.goalSelector.getAvailableGoals()) {
                    if (g.getGoal() instanceof SitWhenOrderedToGoal s) {
                        sit = s;
                    }
                }
                if (on) {
                    check(sit != null && sit.canUse(), "an untamed wolf ordered to sit sits");
                }
                wolf.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-TN-13: loading Trusted replaces the trusted players. */
    @GameTest(template = T)
    public static void animals_tame_fox_trust_reload(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_MOB_DATA, on, () -> {
                Fox fox = still(helper, EntityType.FOX, new BlockPos(3, 2, 3));
                call(fox, Fox.class, "addTrustedUUID", new Class<?>[] {UUID.class}, UUID.randomUUID());
                CompoundTag tag = fox.saveWithoutId(new CompoundTag());
                tag.put("Trusted", new ListTag());
                fox.load(tag);
                @SuppressWarnings("unchecked")
                List<UUID> trusted = (List<UUID>) call(fox, Fox.class, "getTrustedUUIDs", new Class<?>[0]);
                boolean empty = trusted.stream().allMatch(u -> u == null);
                check(empty == on, "trusted cleared=" + empty + " (switch " + on + ")");
                fox.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-TN-04: crouch depth 5. */
    @GameTest(template = T)
    public static void animals_tame_fox_crouch_depth(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_FOX_POUNCE, on, () -> {
                Fox fox = still(helper, EntityType.FOX, new BlockPos(3, 2, 3));
                fox.setIsCrouching(true);
                set(fox, Fox.class, "crouchAmount", 4.9F);
                fox.tick();
                float depth = (Float) get(fox, Fox.class, "crouchAmount");
                check(Math.abs(depth - (on ? 5.0F : 3.0F)) < 1.0E-4F && fox.isFullyCrouched(), "crouch " + depth + " (switch " + on + ")");
                fox.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-TN-05: polar bear cubs do not hunt foxes. */
    @GameTest(template = T)
    public static void animals_tame_polar_bear_cub(GameTestHelper helper) {
        Fox fox = still(helper, EntityType.FOX, new BlockPos(6, 2, 3));
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_POLAR_BEAR_CUBS, on, () -> {
                PolarBear cub = still(helper, EntityType.POLAR_BEAR, new BlockPos(3, 2, 3));
                cub.setBaby(true);
                TargetingConditions conditions = null;
                for (WrappedGoal g : cub.targetSelector.getAvailableGoals()) {
                    if (g.getGoal() instanceof NearestAttackableTargetGoal<?> goal && get(goal, NearestAttackableTargetGoal.class, "targetType") == Fox.class) {
                        conditions = (TargetingConditions) get(goal, NearestAttackableTargetGoal.class, "targetConditions");
                    }
                }
                check(conditions != null, "fox goal present");
                boolean hunts = conditions.test(cub, fox);
                check(hunts != on, "cub hunts the fox=" + hunts + " (switch " + on + ")");
                cub.discard();
            });
        }
        fox.discard();
        helper.succeed();
    }

    /** PAS-TN-10: sneaking with shears does not remove wolf armour natively. */
    @GameTest(template = T)
    public static void animals_tame_wolf_armor_sneak(GameTestHelper helper) {
        for (boolean on : new boolean[] {true, false}) {
            run(ParityConfig.NATIVE_WOLF_ARMOR_SHEARING, on, () -> {
                ServerPlayer player = helper.makeMockServerPlayerInLevel();
                player.setGameMode(GameType.SURVIVAL);
                Wolf wolf = still(helper, EntityType.WOLF, new BlockPos(4, 2, 4));
                wolf.tame(player);
                wolf.setBodyArmorItem(new ItemStack(Items.WOLF_ARMOR));
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                player.setShiftKeyDown(true);
                wolf.mobInteract(player, InteractionHand.MAIN_HAND);
                check(wolf.hasArmor() == on, "armour kept while sneaking=" + wolf.hasArmor() + " (switch " + on + ")");
                player.setShiftKeyDown(false);
                if (!wolf.hasArmor()) {
                    wolf.setBodyArmorItem(new ItemStack(Items.WOLF_ARMOR));
                }
                wolf.mobInteract(player, InteractionHand.MAIN_HAND);
                check(!wolf.hasArmor(), "plain shears remove it (switch " + on + ", owned " + wolf.isOwnedBy(player) + ", body " + wolf.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.BODY) + ", sitting " + wolf.isOrderedToSit() + ")");
                wolf.discard();
                player.discard();
            });
        }
        helper.succeed();
    }

    /** PAS-TN-03: VB mobs are imitated with their own sound. PAS-TN-14: the native tags load. */
    @GameTest(template = T)
    public static void animals_tame_parrot_and_tags(GameTestHelper helper) {
        EntityType<?> creaking = com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes.CREAKING.get();
        SoundEvent on = with(ParityConfig.NATIVE_PARROT_IMITATIONS, true, () -> (SoundEvent) call(null, Parrot.class, "getImitatedSound", new Class<?>[] {EntityType.class}, creaking));
        SoundEvent off = with(ParityConfig.NATIVE_PARROT_IMITATIONS, false, () -> (SoundEvent) call(null, Parrot.class, "getImitatedSound", new Class<?>[] {EntityType.class}, creaking));
        check(on != SoundEvents.PARROT_AMBIENT && on != null, "native creaking imitation " + on);
        check(off == SoundEvents.PARROT_AMBIENT, "1.21.1 plain squawk " + off);
        check(new ItemStack(Items.RED_DYE).is(CollarTags.WOLF_COLLAR_DYES) && new ItemStack(Items.RED_DYE).is(CollarTags.CAT_COLLAR_DYES), "dyes are collar dyes");
        check(new ItemStack(Items.CAKE).is(CollarTags.PANDA_EATS_FROM_GROUND) && new ItemStack(Items.BAMBOO).is(CollarTags.PANDA_EATS_FROM_GROUND), "panda ground food");
        helper.succeed();
    }
}
