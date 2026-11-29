package com.coolfreeze23.vbparity.hostile;

import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.call;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.check;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.get;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.set;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.sw;
import static com.coolfreeze23.vbparity.hostile.HostileTestUtil.types;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.end.DragonRespawnAnimation;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Bosses, projectiles, the End fight and light as in the current game (findings vanilla-hostile.md). */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class HostileBossGameTests {
    private static final String T = "mayhem_small";
    private static final String BIG = "ghast_big";

    private static void clearAbsolute(ServerLevel level, BlockPos center, int radius, int down, int up) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -down, -radius), center.offset(radius, up, radius))) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
    }

    private static void discardAround(ServerLevel level, Class<? extends Entity> type, BlockPos center, double r) {
        level.getEntitiesOfClass(type, new AABB(center).inflate(r)).forEach(Entity::discard);
    }

    /** A spot in the sky over the test, far above every structure, for podiums. */
    private static BlockPos sky(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(12, 0, 12));
        return new BlockPos(base.getX(), 200, base.getZ());
    }

    // ---------------------------------------------------------------- HOS-B01, B02

    private static double fireballStep(GameTestHelper h) {
        Vec3 start = h.absoluteVec(new Vec3(2.5, 3.5, 3.5));
        SmallFireball fireball = new SmallFireball(h.getLevel(), start.x, start.y, start.z, new Vec3(1.0, 0.0, 0.0));
        fireball.tick();
        return fireball.getX() - start.x;
    }

    @GameTest(template = T)
    public static void hostile_fireball_moves_with_new_velocity(GameTestHelper h) {
        for (int x = 1; x <= 5; x++) {
            for (int y = 2; y <= 5; y++) {
                for (int z = 1; z <= 5; z++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
        double on = sw(ParityConfig.NATIVE_HURTING_PROJECTILE_TICK, true, () -> fireballStep(h));
        check(Math.abs(on - 0.19) < 1e-6, "a fireball's first step should be (0.1 + 0.1) * 0.95 = 0.19, got " + on);
        double off = sw(ParityConfig.NATIVE_HURTING_PROJECTILE_TICK, false, () -> fireballStep(h));
        check(Math.abs(off - 0.1) < 1e-6, "switch off: 1.21.1 moves with last tick's velocity 0.1, got " + off);
        h.succeed();
    }

    private static double skullBoxOffset(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        WitherBoss wither = EntityType.WITHER.create(level);
        wither.moveTo(h.absoluteVec(new Vec3(3.5, 1.0, 3.5)));
        call(WitherBoss.class, wither, "performRangedAttack", types(int.class, double.class, double.class, double.class, boolean.class),
            0, wither.getX() + 10.0, wither.getY() + 3.0, wither.getZ(), false);
        List<WitherSkull> skulls = level.getEntitiesOfClass(WitherSkull.class, new AABB(wither.blockPosition()).inflate(8.0));
        check(skulls.size() == 1, "expected one wither skull, found " + skulls.size());
        WitherSkull skull = skulls.get(0);
        double offset = skull.getBoundingBox().getBottomCenter().distanceTo(skull.position());
        skull.discard();
        return offset;
    }

    @GameTest(template = T)
    public static void hostile_wither_skull_spawns_with_hitbox(GameTestHelper h) {
        double on = sw(ParityConfig.NATIVE_WITHER_SKULL_SPAWN, true, () -> skullBoxOffset(h));
        check(on < 1e-6, "the wither skull's hitbox is " + on + " away from the skull");
        double off = sw(ParityConfig.NATIVE_WITHER_SKULL_SPAWN, false, () -> skullBoxOffset(h));
        check(off > 0.5, "switch off: 1.21.1 leaves the box at the wither's feet, offset " + off);
        h.succeed();
    }

    private static boolean fireballDrawnAtSpawn(GameTestHelper h) {
        Vec3 start = h.absoluteVec(new Vec3(2.5, 3.5, 3.5));
        SmallFireball fireball = new SmallFireball(h.getLevel(), start.x, start.y, start.z, new Vec3(1.0, 0.0, 0.0));
        return fireball.shouldRenderAtSqrDistance(4.0);
    }

    @GameTest(template = T)
    public static void hostile_fireball_hidden_at_spawn(GameTestHelper h) {
        check(!sw(ParityConfig.NATIVE_FIREBALL_RENDER, true, () -> fireballDrawnAtSpawn(h)), "a new fireball 2 blocks from the camera is drawn");
        check(sw(ParityConfig.NATIVE_FIREBALL_RENDER, false, () -> fireballDrawnAtSpawn(h)), "switch off: 1.21.1 draws it");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-B03..B06

    private static EnderDragon dragon(GameTestHelper h) {
        EnderDragon dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
        dragon.moveTo(h.absoluteVec(new Vec3(12.0, 4.0, 12.0)));
        dragon.setSilent(true);
        return dragon;
    }

    private static double sittingKnockback(GameTestHelper h) {
        EnderDragon dragon = dragon(h);
        dragon.getPhaseManager().setPhase(EnderDragonPhase.SITTING_SCANNING);
        dragon.setDeltaMovement(Vec3.ZERO);
        dragon.knockback(0.4, 1.0, 0.0);
        return dragon.getDeltaMovement().length();
    }

    @GameTest(template = BIG)
    public static void hostile_perched_dragon_ignores_knockback(GameTestHelper h) {
        check(sw(ParityConfig.NATIVE_DRAGON_PERCH_KNOCKBACK, true, () -> sittingKnockback(h)) == 0.0, "a perched dragon was knocked back");
        check(sw(ParityConfig.NATIVE_DRAGON_PERCH_KNOCKBACK, false, () -> sittingKnockback(h)) > 0.0, "switch off: 1.21.1 knocks it back");
        h.succeed();
    }

    private static double partRise(GameTestHelper h) {
        EnderDragon dragon = dragon(h);
        EnderDragonPart part = dragon.getSubEntities()[0];
        part.setPos(dragon.position());
        double before = part.getY();
        call(EnderDragon.class, dragon, "tickDeath", types());
        return part.getY() - before;
    }

    @GameTest(template = BIG)
    public static void hostile_dragon_parts_rise_while_dying(GameTestHelper h) {
        double on = sw(ParityConfig.NATIVE_DRAGON_DEATH_PARTS, true, () -> partRise(h));
        check(Math.abs(on - 0.1F) < 1e-6, "a dragon part should rise 0.1 per death tick, rose " + on);
        double off = sw(ParityConfig.NATIVE_DRAGON_DEATH_PARTS, false, () -> partRise(h));
        check(off == 0.0, "switch off: 1.21.1 leaves the parts behind, moved " + off);
        h.succeed();
    }

    private static boolean deathFinishesPast200(GameTestHelper h) {
        EnderDragon dragon = dragon(h);
        set(dragon, "dragonDeathTime", 250);
        call(EnderDragon.class, dragon, "tickDeath", types());
        discardAround(h.getLevel(), ExperienceOrb.class, dragon.blockPosition(), 6.0);
        return dragon.isRemoved();
    }

    @GameTest(template = BIG)
    public static void hostile_dragon_death_finishes_past_200(GameTestHelper h) {
        check(sw(ParityConfig.NATIVE_DRAGON_SAVED_STATE, true, () -> deathFinishesPast200(h)), "a dragon with death time 250 never finished dying");
        check(!sw(ParityConfig.NATIVE_DRAGON_SAVED_STATE, false, () -> deathFinishesPast200(h)), "switch off: 1.21.1 only finishes at exactly 200");
        h.succeed();
    }

    private static float sittingDamageAfterReload(GameTestHelper h) {
        EnderDragon dragon = dragon(h);
        set(dragon, "sittingDamageReceived", 12.5F);
        CompoundTag tag = new CompoundTag();
        dragon.addAdditionalSaveData(tag);
        EnderDragon reloaded = dragon(h);
        reloaded.readAdditionalSaveData(tag);
        return get(reloaded, "sittingDamageReceived");
    }

    @GameTest(template = BIG)
    public static void hostile_dragon_saves_perch_damage(GameTestHelper h) {
        check(sw(ParityConfig.NATIVE_DRAGON_SAVED_STATE, true, () -> sittingDamageAfterReload(h)) == 12.5F, "the perch damage counter was not saved");
        check(sw(ParityConfig.NATIVE_DRAGON_SAVED_STATE, false, () -> sittingDamageAfterReload(h)) == 0.0F, "switch off: 1.21.1 restarts at 0");
        h.succeed();
    }

    // ---------------------------------------------------------------- the dragon fight

    private static EndDragonFight fight(GameTestHelper h, BlockPos origin, boolean killed, Optional<BlockPos> portal, Optional<List<Integer>> gateways) {
        EndDragonFight.Data data = new EndDragonFight.Data(false, killed, killed, false, Optional.empty(), portal, gateways);
        return new EndDragonFight(h.getLevel(), 4242L, data, origin);
    }

    @GameTest(template = T)
    public static void hostile_gateways_refill_when_empty(GameTestHelper h) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        List<Integer> reference = get(fight(h, origin, false, Optional.empty(), Optional.empty()), "gateways");
        List<Integer> on = sw(ParityConfig.NATIVE_GATEWAY_REFILL, true,
            () -> get(fight(h, origin, false, Optional.empty(), Optional.of(List.of())), "gateways"));
        check(on.equals(reference), "a fight saved with no gateways should refill the seeded 20, got " + on);
        List<Integer> off = sw(ParityConfig.NATIVE_GATEWAY_REFILL, false,
            () -> get(fight(h, origin, false, Optional.empty(), Optional.of(List.of())), "gateways"));
        check(off.isEmpty(), "switch off: 1.21.1 keeps the empty list");
        h.succeed();
    }

    private static void tickWithPlayer(GameTestHelper h, EndDragonFight fight, BlockPos playerAt) {
        ServerPlayer player = HostileTestUtil.survival(h, new Vec3(1.5, 2.0, 1.5));
        player.setPos(playerAt.getX() + 0.5, playerAt.getY(), playerAt.getZ() + 0.5);
        try {
            fight.tick();
        } finally {
            HostileTestUtil.remove(player);
            set(fight, "ticksSinceLastPlayerScan", 21);
            fight.tick();
        }
    }

    private static DragonRespawnAnimation stageAfterUnloadedTick(GameTestHelper h) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO).offset(6000, 0, 6000);
        EndDragonFight fight = fight(h, origin, true, Optional.of(sky(h)), Optional.empty());
        ((DragonFightAccess) fight).vbp$restoreRespawn(DragonRespawnAnimation.START, 0, List.of());
        sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, false, () -> tickWithPlayer(h, fight, origin.above(128)));
        return get(fight, "respawnStage");
    }

    @GameTest(template = T)
    public static void hostile_dragon_fight_waits_for_arena(GameTestHelper h) {
        check(sw(ParityConfig.NATIVE_DRAGON_FIGHT_LOAD_CHECK, true, () -> stageAfterUnloadedTick(h)) == DragonRespawnAnimation.START,
            "the respawn sequence ran while the arena was not loaded");
        check(sw(ParityConfig.NATIVE_DRAGON_FIGHT_LOAD_CHECK, false, () -> stageAfterUnloadedTick(h)) != DragonRespawnAnimation.START,
            "switch off: 1.21.1 runs it anyway");
        h.succeed();
    }

    @GameTest(template = BIG, timeoutTicks = 100)
    public static void hostile_dragon_respawn_saved_and_aborted(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(12, 1, 12));
        BlockPos sky = sky(h);
        EndCrystal crystal = new EndCrystal(level, origin.getX() + 0.5, origin.getY() + 2, origin.getZ() + 0.5);
        level.addFreshEntity(crystal);
        try {
            // saved and restored
            EndDragonFight first = fight(h, origin, true, Optional.of(sky), Optional.empty());
            ((DragonFightAccess) first).vbp$restoreRespawn(DragonRespawnAnimation.SUMMONING_PILLARS, 37, List.of(crystal.getUUID()));
            CompoundTag tag = sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, true, () -> DragonRespawnData.write(first, new CompoundTag()));
            EndDragonFight second = fight(h, origin, true, Optional.of(sky), Optional.empty());
            sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, true, () -> DragonRespawnData.read(tag, second));
            DragonFightAccess restored = (DragonFightAccess) second;
            check(restored.vbp$respawnStage() == DragonRespawnAnimation.SUMMONING_PILLARS && restored.vbp$respawnTime() == 37
                && restored.vbp$respawnCrystalIds().equals(List.of(crystal.getUUID())), "the respawn sequence did not survive a save");
            check(sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, false, () -> DragonRespawnData.write(first, new CompoundTag())).isEmpty(),
                "switch off: nothing is saved, as in 1.21.1");

            // a crystal left: the sequence goes on
            EndDragonFight live = fight(h, origin, true, Optional.of(sky), Optional.empty());
            live.skipArenaLoadedCheck();
            ((DragonFightAccess) live).vbp$restoreRespawn(DragonRespawnAnimation.START, 0, List.of(crystal.getUUID()));
            sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, true, () -> tickWithPlayer(h, live, origin));
            check(get(live, "respawnStage") == DragonRespawnAnimation.PREPARING_TO_SUMMON_PILLARS, "the sequence did not go on with its crystal loaded");

            // no crystal left: aborted, the exit portal comes back
            EndDragonFight orphan = fight(h, origin, true, Optional.of(sky), Optional.empty());
            orphan.skipArenaLoadedCheck();
            ((DragonFightAccess) orphan).vbp$restoreRespawn(DragonRespawnAnimation.START, 0, List.of(UUID.randomUUID()));
            sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, true, () -> tickWithPlayer(h, orphan, origin));
            check(get(orphan, "respawnStage") == null, "a respawn with no crystals left was not aborted");
            check(level.getBlockState(sky.offset(1, 0, 0)).is(Blocks.END_PORTAL), "the aborted respawn did not bring the exit portal back");

            EndDragonFight orphanOff = fight(h, origin, true, Optional.of(sky), Optional.empty());
            orphanOff.skipArenaLoadedCheck();
            ((DragonFightAccess) orphanOff).vbp$restoreRespawn(DragonRespawnAnimation.START, 0, List.of(UUID.randomUUID()));
            sw(ParityConfig.NATIVE_DRAGON_RESPAWN_PERSISTENCE, false, () -> tickWithPlayer(h, orphanOff, origin));
            check(get(orphanOff, "respawnStage") != null, "switch off: 1.21.1 never aborts on its own");
        } finally {
            crystal.discard();
            clearAbsolute(level, sky, 5, 2, 34);
            discardAround(level, ItemEntity.class, sky, 8.0);
        }
        h.succeed();
    }

    private static DragonRespawnAnimation respawnWithCrystalsAt3(GameTestHelper h, BlockPos sky) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(12, 1, 12));
        EndDragonFight fight = fight(h, origin, true, Optional.of(sky), Optional.empty());
        List<EndCrystal> crystals = new java.util.ArrayList<>();
        for (net.minecraft.core.Direction direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            BlockPos at = sky.above().relative(direction, 4);
            EndCrystal crystal = new EndCrystal(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            level.addFreshEntity(crystal);
            crystals.add(crystal);
        }
        try {
            fight.tryRespawn();
            return get(fight, "respawnStage");
        } finally {
            crystals.forEach(Entity::discard);
            clearAbsolute(level, sky, 5, 2, 34);
        }
    }

    @GameTest(template = BIG, timeoutTicks = 200)
    public static void hostile_respawn_crystals_three_blocks_out(GameTestHelper h) {
        BlockPos sky = sky(h).above(40);
        check(sw(ParityConfig.NATIVE_RESPAWN_CRYSTAL_RADIUS, true, () -> respawnWithCrystalsAt3(h, sky)) == DragonRespawnAnimation.START,
            "crystals 4 blocks from the portal centre (inside the radius-3 search box) did not start the respawn");
        check(sw(ParityConfig.NATIVE_RESPAWN_CRYSTAL_RADIUS, false, () -> respawnWithCrystalsAt3(h, sky)) == null,
            "switch off: 1.21.1 looks 2 blocks out");
        h.succeed();
    }

    private static int dropsFromActivePodium(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos sky = sky(h).above(20);
        level.setBlock(sky.offset(1, 1, 0), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(sky.offset(3, -1, 0), Blocks.COBBLESTONE.defaultBlockState(), 3);
        try {
            new EndPodiumFeature(true).place(NoneFeatureConfiguration.INSTANCE, level, level.getChunkSource().getGenerator(), RandomSource.create(), sky);
            int drops = 0;
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(sky).inflate(8.0))) {
                if (item.getItem().is(Items.STONE) || item.getItem().is(Items.COBBLESTONE)) {
                    drops += item.getItem().getCount();
                }
                item.discard();
            }
            return drops;
        } finally {
            clearAbsolute(level, sky, 5, 2, 34);
        }
    }

    @GameTest(template = BIG)
    public static void hostile_exit_portal_drops_blocks(GameTestHelper h) {
        int on = sw(ParityConfig.NATIVE_EXIT_PORTAL_DROPS, true, () -> dropsFromActivePodium(h));
        check(on == 2, "activating the exit portal should drop the 2 blocks in its way, dropped " + on);
        int off = sw(ParityConfig.NATIVE_EXIT_PORTAL_DROPS, false, () -> dropsFromActivePodium(h));
        check(off == 0, "switch off: 1.21.1 deletes them, dropped " + off);
        h.succeed();
    }

    private static int exitPortalY(GameTestHelper h, BlockPos column) {
        ServerLevel level = h.getLevel();
        for (int y = 58; y <= 70; y++) {
            level.setBlock(new BlockPos(column.getX(), y, column.getZ()), Blocks.BEDROCK.defaultBlockState(), 2);
        }
        try {
            EndDragonFight fight = fight(h, column.atY(0), true, Optional.empty(), Optional.empty());
            call(EndDragonFight.class, fight, "spawnExitPortal", types(boolean.class), false);
            BlockPos portal = get(fight, "portalLocation");
            return portal.getY();
        } finally {
            clearAbsolute(level, column.atY(64), 5, 8, 40);
        }
    }

    @GameTest(template = BIG)
    public static void hostile_exit_portal_bedrock_search_floor(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos column = h.absolutePos(new BlockPos(12, 0, 12));
        int on = sw(ParityConfig.NATIVE_EXIT_PORTAL_PLACEMENT, true, () -> exitPortalY(h, column));
        check(on == 63, "a new exit portal should stop its bedrock search at y 63, got " + on);
        int off = sw(ParityConfig.NATIVE_EXIT_PORTAL_PLACEMENT, false, () -> exitPortalY(h, column));
        int expectedOff = level.getSeaLevel() >= 63 ? 63 : 57;
        check(off == expectedOff, "switch off: 1.21.1 searches down to the sea level " + level.getSeaLevel() + ", got " + off);
        h.succeed();
    }

    @GameTest(template = T)
    public static void hostile_dimension_type_dragon_fight_field(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Holder<DimensionType> endType = level.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE).getHolderOrThrow(BuiltinDimensionTypes.END);
        JsonObject json = DimensionType.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, endType.value()).getOrThrow().getAsJsonObject();
        check(!json.has(DragonFightDimensions.FIELD), "the built-in End type should not carry the field (1.21.1 data)");
        json.addProperty(DragonFightDimensions.FIELD, false);
        DimensionType noFight = DimensionType.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        check(Boolean.FALSE.equals(DragonFightDimensions.explicit(noFight)), "has_ender_dragon_fight was not read");
        JsonObject again = DimensionType.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, noFight).getOrThrow().getAsJsonObject();
        check(again.has(DragonFightDimensions.FIELD) && !again.get(DragonFightDimensions.FIELD).getAsBoolean(), "the field was not written back");
        check(!DragonFightDimensions.shouldHaveFight(Level.END, Holder.direct(noFight), true), "an End type with has_ender_dragon_fight false still has a fight");
        check(!DragonFightDimensions.shouldHaveFight(Level.OVERWORLD, Holder.direct(noFight), false)
            && DragonFightDimensions.shouldHaveFight(Level.END, endType, false), "switch off: the 1.21.1 rule (the End with the End type)");
        json.addProperty(DragonFightDimensions.FIELD, true);
        DimensionType withFight = DimensionType.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        check(DragonFightDimensions.shouldHaveFight(Level.OVERWORLD, Holder.direct(withFight), true), "a custom dimension with the field has no fight");
        check(!DragonFightDimensions.shouldHaveFight(Level.OVERWORLD, Holder.direct(withFight), false), "switch off: 1.21.1 runs fights only in the End");
        check(DragonFightDimensions.shouldHaveFight(Level.END, endType, true), "the End without the field lost its fight");
        ServerLevel end = level.getServer().getLevel(Level.END);
        check(end == null || end.getDragonFight() != null, "the End level has no dragon fight");
        h.succeed();
    }

    // ---------------------------------------------------------------- HOS-S04

    @GameTest(template = T)
    public static void hostile_end_ambient_light(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        check(end != null, "test setup: no End");
        BlockPos inStone = new BlockPos(5, 50, 5);
        end.getChunk(inStone);
        float on = sw(ParityConfig.NATIVE_END_AMBIENT_LIGHT, true, () -> end.getLightLevelDependentMagicValue(inStone));
        float off = sw(ParityConfig.NATIVE_END_AMBIENT_LIGHT, false, () -> end.getLightLevelDependentMagicValue(inStone));
        float raw = end.getMaxLocalRawBrightness(inStone) / 15.0F;
        float curve = raw / (4.0F - 3.0F * raw);
        check(Math.abs(on - (0.25F + 0.75F * curve)) < 1e-6, "End brightness should use ambient 0.25, got " + on);
        check(Math.abs(off - curve) < 1e-6, "switch off: 1.21.1 uses 0.0, got " + off);
        check(on != off, "test setup: the spot is fully lit, both curves give 1");
        h.succeed();
    }
}
