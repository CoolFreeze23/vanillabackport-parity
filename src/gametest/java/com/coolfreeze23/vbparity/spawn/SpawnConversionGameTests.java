package com.coolfreeze23.vbparity.spawn;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.lang.reflect.Method;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native 26.2 mob conversion (ConversionType.SINGLE / SPLIT_ON_DEATH) for the vanilla conversions. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class SpawnConversionGameTests {
    private static final String T = "mayhem_small";
    private static final String TAG = "vbp_conversion";
    private static final String TEAM = "vbp_conversion";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R withConversions(boolean on, Supplier<R> body) {
        boolean previous = ParityConfig.NATIVE_MOB_CONVERSIONS.get();
        ParityConfig.NATIVE_MOB_CONVERSIONS.set(on);
        try {
            return body.get();
        } finally {
            ParityConfig.NATIVE_MOB_CONVERSIONS.set(previous);
        }
    }

    private static PlayerTeam team(ServerLevel level) {
        Scoreboard scoreboard = level.getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam(TEAM);
        return team != null ? team : scoreboard.addPlayerTeam(TEAM);
    }

    /** Marks the mob with an effect, a tag, silence, no gravity, a team and a leash. Returns the leash holder. */
    private static Entity prepare(GameTestHelper helper, Mob from) {
        from.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
        from.addTag(TAG);
        from.setSilent(true);
        from.setNoGravity(true);
        helper.getLevel().getScoreboard().addPlayerToTeam(from.getStringUUID(), team(helper.getLevel()));
        Pig holder = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        holder.setNoAi(true);
        from.setLeashedTo(holder, true);
        return holder;
    }

    private static <M extends Mob> M find(GameTestHelper helper, Class<M> type, Mob from) {
        List<M> found = helper.getLevel().getEntitiesOfClass(type, new AABB(from.blockPosition()).inflate(3.0), e -> e != from && e.isAlive());
        check(!found.isEmpty(), "test setup: no converted " + type.getSimpleName());
        return found.get(0);
    }

    /** Native: everything prepare() set is carried over (the leash only for SINGLE), and the old mob leaves the team. */
    private static void checkNative(String what, Mob from, Mob to, Entity holder, boolean leash) {
        check(to.hasEffect(MobEffects.MOVEMENT_SPEED), what + ": effect not carried over");
        check(to.getTags().contains(TAG), what + ": tag not carried over");
        check(to.isSilent() && to.isNoGravity(), what + ": silence / no-gravity not carried over");
        check(to.getTeam() != null && TEAM.equals(to.getTeam().getName()), what + ": team not carried over");
        if (leash) {
            check(to.getLeashHolder() == holder, what + ": leash not carried over");
            check(from.getTeam() == null, what + ": the old mob stayed in the team");
        }
    }

    private static void cleanUp(ServerLevel level, Entity... entities) {
        for (Entity e : entities) {
            if (e != null) {
                if (e instanceof Mob mob && mob.getTeam() != null) {
                    level.getScoreboard().removePlayerFromTeam(mob.getStringUUID(), mob.getTeam());
                }
                e.discard();
            }
        }
    }

    private static void invoke(Object target, Class<?> owner, String name) {
        try {
            Method m = owner.getDeclaredMethod(name);
            m.setAccessible(true);
            m.invoke(target);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("reflection: " + e);
        }
    }

    private static <R> R withDifficulty(MinecraftServer server, Difficulty difficulty, Supplier<R> body) {
        Difficulty previous = server.getWorldData().getDifficulty();
        server.setDifficulty(difficulty, true);
        try {
            return body.get();
        } finally {
            server.setDifficulty(previous, true);
        }
    }

    /** Runs one conversion with the switch on and off. */
    private static <F extends Mob, M extends Mob> void both(GameTestHelper helper, String what, EntityType<F> fromType, Class<M> toType, boolean leash,
                                                            Consumer<F> setup, Consumer<F> convert) {
        for (boolean on : new boolean[] {true, false}) {
            withConversions(on, () -> {
                F from = helper.spawn(fromType, new BlockPos(3, 2, 3));
                setup.accept(from);
                Entity holder = prepare(helper, from);
                convert.accept(from);
                M to = find(helper, toType, from);
                if (on) {
                    checkNative(what, from, to, holder, leash);
                } else {
                    check(!to.getTags().contains(TAG), what + ", switch off: 1.21.1 does not carry tags over");
                }
                cleanUp(helper.getLevel(), from, to, holder);
                // A split leaves several children: remove them all before the next run.
                helper.getLevel().getEntitiesOfClass(toType, new AABB(from.blockPosition()).inflate(3.0)).forEach(e -> cleanUp(helper.getLevel(), e));
                return null;
            });
        }
    }

    /** Mob.convertTo callers (here skeleton to stray): native SINGLE with keepEquipment / preserveCanPickUpLoot. */
    @GameTest(template = T)
    public static void spawn_conversion_convert_to_is_native(GameTestHelper helper) {
        both(helper, "skeleton to stray", EntityType.SKELETON, Stray.class, true, s -> {
        }, s -> invoke(s, Skeleton.class, "doFreezeConversion"));
        helper.succeed();
    }

    /** Mooshroom shearing: native SINGLE(false, false); the cow does not take over the mooshroom's health. */
    @GameTest(template = T)
    public static void spawn_conversion_mooshroom(GameTestHelper helper) {
        both(helper, "mooshroom to cow", EntityType.MOOSHROOM, Cow.class, true, m -> m.setHealth(3.0F), m -> m.shear(SoundSource.PLAYERS));
        Cow cow = withConversions(true, () -> {
            MushroomCow m = helper.spawn(EntityType.MOOSHROOM, new BlockPos(3, 2, 3));
            m.setHealth(3.0F);
            m.shear(SoundSource.PLAYERS);
            return find(helper, Cow.class, m);
        });
        check(cow.getHealth() == cow.getMaxHealth(), "the sheared cow kept the mooshroom's health: " + cow.getHealth());
        cow.discard();
        helper.succeed();
    }

    /** Slime split: native SPLIT_ON_DEATH for each child (no leash transfer; the leash drops). */
    @GameTest(template = T)
    public static void spawn_conversion_slime_split(GameTestHelper helper) {
        both(helper, "slime split", EntityType.SLIME, Slime.class, false, s -> s.setSize(2, true), s -> {
            s.setHealth(0.0F);
            s.remove(Entity.RemovalReason.KILLED);
        });
        helper.succeed();
    }

    /** Lightning on a villager: native SINGLE before the witch's finalizeSpawn. */
    @GameTest(template = T)
    public static void spawn_conversion_villager_to_witch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        withDifficulty(level.getServer(), Difficulty.NORMAL, () -> {
            both(helper, "villager to witch", EntityType.VILLAGER, Witch.class, true, v -> {
            }, v -> v.thunderHit(level, EntityType.LIGHTNING_BOLT.create(level)));
            return null;
        });
        helper.succeed();
    }

    /** Tadpole growth: native SINGLE before the frog's finalizeSpawn. */
    @GameTest(template = T)
    public static void spawn_conversion_tadpole_to_frog(GameTestHelper helper) {
        both(helper, "tadpole to frog", EntityType.TADPOLE, Frog.class, true, t -> {
        }, t -> invoke(t, Tadpole.class, "ageUp"));
        helper.succeed();
    }

    /** Lightning on a pig: native SINGLE(false, true), then the zombified piglin's own equipment roll. */
    @GameTest(template = T)
    public static void spawn_conversion_pig_to_zombified_piglin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        withDifficulty(level.getServer(), Difficulty.NORMAL, () -> {
            both(helper, "pig to zombified piglin", EntityType.PIG, ZombifiedPiglin.class, true, p -> {
            }, p -> p.thunderHit(level, EntityType.LIGHTNING_BOLT.create(level)));
            return null;
        });
        ZombifiedPiglin zp = withConversions(true, () -> withDifficulty(level.getServer(), Difficulty.NORMAL, () -> {
            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(3, 2, 3));
            pig.thunderHit(level, EntityType.LIGHTNING_BOLT.create(level));
            return find(helper, ZombifiedPiglin.class, pig);
        }));
        check(!zp.getMainHandItem().isEmpty(), "the zombified piglin from a pig has no weapon");
        zp.discard();
        helper.succeed();
    }
}
