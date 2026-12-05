package com.coolfreeze23.vbparity.frender;

import com.coolfreeze23.vbparity.frender.client.NativeDragonDeath;
import com.coolfreeze23.vbparity.frender.model.NativeVariantPick;
import com.coolfreeze23.vbparity.frender.particle.NativeParticleCap;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Server-observable parts of the final rendering round: entity culling boxes and near-camera hiding (FIN-RENDER-12),
 * the particle limit rule (FIN-RENDER-01), the weighted variant pick (FIN-RENDER-02) and the dragon dissolve mask
 * (FIN-RENDER-15). Tests that switch a config value off do all their work in one call and switch it back.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class FRenderGameTests {
    private static final String T = "misc_platform";
    private static final double EPS = 1.0E-9;

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void withSwitch(ModConfigSpec.BooleanValue value, boolean on, Runnable body) {
        boolean old = value.get();
        value.set(on);
        try {
            body.run();
        } finally {
            value.set(old);
        }
    }

    private static boolean same(AABB a, AABB b) {
        return Math.abs(a.minX - b.minX) < EPS && Math.abs(a.minY - b.minY) < EPS && Math.abs(a.minZ - b.minZ) < EPS
            && Math.abs(a.maxX - b.maxX) < EPS && Math.abs(a.maxY - b.maxY) < EPS && Math.abs(a.maxZ - b.maxZ) < EPS;
    }

    private static <E extends Entity> E create(GameTestHelper helper, EntityType<E> type) {
        E entity = type.create(helper.getLevel());
        check(entity != null, "could not create " + type);
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        entity.setPos(pos.x, pos.y, pos.z);
        return entity;
    }

    /** Native AbstractMinecartRenderer: a cart showing a block is grown upwards by 3/4 of its display offset, not inflated on all sides. */
    @GameTest(template = T)
    public static void frender_minecart_culling_box(GameTestHelper helper) {
        Minecart cart = create(helper, EntityType.MINECART);
        cart.setDisplayBlockState(Blocks.DIRT.defaultBlockState());
        cart.setDisplayOffset(6);
        AABB box = cart.getBoundingBox();
        AABB nativeBox = box.expandTowards(0.0, 6 * 0.75F / 16.0F, 0.0);
        AABB oldBox = box.inflate(6 / 16.0);
        check(same(cart.getBoundingBoxForCulling(), nativeBox), "minecart culling box " + cart.getBoundingBoxForCulling() + ", native " + nativeBox);
        Minecart plain = create(helper, EntityType.MINECART);
        check(same(plain.getBoundingBoxForCulling(), plain.getBoundingBox()), "an empty minecart is culled by its own box");
        withSwitch(ParityConfig.NATIVE_ENTITY_CULLING, false, () ->
            check(same(cart.getBoundingBoxForCulling(), oldBox), "switch off: minecart culling box should be 1.21.1's " + oldBox));
        helper.succeed();
    }

    /** Native ThrownTridentRenderer: the culling box is the trident's box grown by 1.5 blocks. */
    @GameTest(template = T)
    public static void frender_trident_culling_box(GameTestHelper helper) {
        Entity trident = create(helper, EntityType.TRIDENT);
        AABB box = trident.getBoundingBox();
        check(same(trident.getBoundingBoxForCulling(), box.inflate(1.5)), "trident culling box " + trident.getBoundingBoxForCulling());
        Entity arrow = create(helper, EntityType.ARROW);
        check(same(arrow.getBoundingBoxForCulling(), arrow.getBoundingBox()), "an arrow keeps its own box");
        withSwitch(ParityConfig.NATIVE_ENTITY_CULLING, false, () ->
            check(same(trident.getBoundingBoxForCulling(), box), "switch off: trident culling box should be its own box"));
        helper.succeed();
    }

    /**
     * Native ThrowableProjectile, EyeOfEnder and WindCharge.shouldRenderAtSqrDistance: hidden during the first 2 ticks
     * within 3.5 blocks of the camera position; a breeze wind charge is never hidden.
     */
    @GameTest(template = T)
    public static void frender_projectiles_hidden_near_camera(GameTestHelper helper) {
        Entity snowball = create(helper, EntityType.SNOWBALL);
        Entity eye = create(helper, EntityType.EYE_OF_ENDER);
        Entity windCharge = create(helper, EntityType.WIND_CHARGE);
        Entity breezeCharge = create(helper, EntityType.BREEZE_WIND_CHARGE);
        for (Entity e : new Entity[] {snowball, eye, windCharge}) {
            check(!e.shouldRenderAtSqrDistance(4.0), e.getType() + " should be hidden 2 blocks from the camera on its first tick");
            check(e.shouldRenderAtSqrDistance(16.0), e.getType() + " should be drawn 4 blocks from the camera");
            e.tickCount = 2;
            check(e.shouldRenderAtSqrDistance(4.0), e.getType() + " should be drawn from its third tick");
            e.tickCount = 0;
        }
        check(breezeCharge.shouldRenderAtSqrDistance(4.0), "a breeze wind charge is never hidden near the camera");
        withSwitch(ParityConfig.NATIVE_ENTITY_CULLING, false, () -> {
            for (Entity e : new Entity[] {snowball, eye, windCharge}) {
                check(e.shouldRenderAtSqrDistance(4.0), "switch off: " + e.getType() + " is left to 1.21.1's renderer test");
            }
        });
        helper.succeed();
    }

    /** Native ParticleGroup.add: full at 16384, and from 12288 a new particle is kept with probability ((16384 - size) / 4096)^2. */
    @GameTest(template = T)
    public static void frender_particle_cap(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42L);
        check(NativeParticleCap.accept(100, random), "a small group takes every particle");
        check(NativeParticleCap.accept(12287, random), "below 12288 every particle is kept");
        check(!NativeParticleCap.accept(16384, random), "a full group (16384) refuses new particles");
        int kept = 0;
        int tries = 20000;
        for (int i = 0; i < tries; i++) {
            if (NativeParticleCap.accept(14336, random)) {
                kept++;
            }
        }
        double rate = kept / (double) tries;
        check(Math.abs(rate - 0.25) < 0.02, "at 14336 particles about 1 in 4 is kept, got " + rate);
        RandomSource a = RandomSource.create(7L);
        RandomSource b = RandomSource.create(7L);
        boolean nativeDraw = NativeParticleCap.accept(13000, a);
        float freeSpace = (16384 - 13000) / 4096.0F;
        check(nativeDraw == b.nextFloat() < freeSpace * freeSpace, "the reservoir draw is one nextFloat against the squared free space");
        withSwitch(ParityConfig.NATIVE_PARTICLE_CAP, false, () ->
            check(NativeParticleCap.accept(16384, random) && NativeParticleCap.accept(20000, random), "switch off: 1.21.1 always adds"));
        helper.succeed();
    }

    /** Native WeightedList.getRandomOrThrow: the variant index is {@code random.nextInt(totalWeight)}. */
    @GameTest(template = T)
    public static void frender_variant_pick(GameTestHelper helper) {
        check(NativeVariantPick.applies(4), "the native pick applies to weighted models");
        boolean differs = false;
        for (long seed = 0; seed < 64; seed++) {
            RandomSource nativeRandom = RandomSource.create(seed);
            RandomSource ours = RandomSource.create(seed);
            RandomSource old = RandomSource.create(seed);
            int expected = nativeRandom.nextInt(4);
            int got = NativeVariantPick.index(NativeVariantPick.pick(ours, 4), 4);
            check(got == expected, "seed " + seed + ": variant " + got + ", native " + expected);
            differs |= NativeVariantPick.index(old.nextLong(), 4) != expected;
        }
        check(differs, "1.21.1's pick should differ from the native one for some seeds");
        withSwitch(ParityConfig.NATIVE_BLOCK_VARIANT_PICK, false, () ->
            check(!NativeVariantPick.applies(4), "switch off: the 1.21.1 pick is kept"));
        helper.succeed();
    }

    /** FIN-RENDER-15: 1.21.1's alpha pass on the inverted mask keeps exactly the pixels native's dissolve keeps, per frame. */
    @GameTest(template = T)
    public static void frender_dragon_dissolve_mask(GameTestHelper helper) {
        float[] partials = {0.0F, 0.25F, 0.5F, 0.999F};
        for (int death = 1; death <= 200; death++) {
            for (float partial : partials) {
                for (int a = 0; a <= 255; a++) {
                    check(NativeDragonDeath.nativeKeeps(a, death, partial) == NativeDragonDeath.alphaPassKeeps(a, death, partial),
                        "mask alpha " + a + " at death time " + death + " + " + partial);
                }
            }
        }
        check(NativeDragonDeath.vertexAlpha(100, 0.5F) != NativeDragonDeath.vertexAlpha(100, 0.0F), "the dissolve moves within a tick");
        helper.succeed();
    }
}
