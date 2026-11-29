package com.coolfreeze23.vbparity.sulfur;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Engine round: SULFUR-15 tnt_explodes, AI-SLF-D1 shears cut the leash first, native flint and steel dispenser on cubes,
 * TPHYS-BE01 native slime/bed bounce for every entity. Gamerule and switch changes are made and undone inside one tick.
 */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class SulfurEngineGameTests {
    private static final String BOX = "sulfur_box";

    private static GameRules.BooleanValue rule(GameTestHelper helper) {
        GameRules.Key<GameRules.BooleanValue> key = TntExplodes.key();
        helper.assertTrue(key != null, "tnt_explodes gamerule not registered");
        return helper.getLevel().getGameRules().getRule(key);
    }

    private static void withRuleOff(GameTestHelper helper, Runnable body) {
        GameRules.BooleanValue rule = rule(helper);
        rule.set(false, helper.getLevel().getServer());
        try {
            body.run();
        } finally {
            rule.set(true, helper.getLevel().getServer());
        }
    }

    private static void withSwitchOff(Runnable body) {
        ParityConfig.NATIVE_GAMERULES.set(false);
        try {
            body.run();
        } finally {
            ParityConfig.NATIVE_GAMERULES.set(true);
        }
    }

    private static int primed(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(PrimedTnt.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).size();
    }

    private static void clearPrimed(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(PrimedTnt.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).forEach(PrimedTnt::discard);
    }

    // ---------------------------------------------------------------- SULFUR-15

    @GameTest(template = BOX)
    public static void sulfur_e_tnt_explodes_rule(GameTestHelper helper) {
        GameRules.Key<GameRules.BooleanValue> key = TntExplodes.key();
        helper.assertTrue(key != null, "tnt_explodes gamerule not registered");
        helper.assertTrue(key.getId().equals("tnt_explodes"), "native id is tnt_explodes, got " + key.getId());
        helper.assertTrue(key.getCategory() == GameRules.Category.MISC, "native category MISC");
        helper.assertTrue(new GameRules().getBoolean(key), "native default true");
        helper.succeed();
    }

    /** Rule off: a powered TNT block stays, flint and steel shows the message and passes, an exploded block chains nothing. */
    @GameTest(template = BOX)
    public static void sulfur_e_tnt_block_rule_off(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos tnt = new BlockPos(2, 2, 2);
        BlockPos lit = new BlockPos(5, 2, 5);
        withRuleOff(helper, () -> {
            helper.setBlock(tnt, Blocks.TNT);
            helper.setBlock(tnt.east(), Blocks.REDSTONE_BLOCK);
            helper.assertBlockPresent(Blocks.TNT, tnt);
            helper.assertTrue(primed(helper) == 0, "powered TNT primed with tnt_explodes off");

            helper.setBlock(lit, Blocks.TNT);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
            player.setItemInHand(InteractionHand.MAIN_HAND, flint);
            BlockPos abs = helper.absolutePos(lit);
            BlockState state = level.getBlockState(abs);
            ItemInteractionResult result = state.useItemOn(flint, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
            helper.assertTrue(result == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION, "flint and steel result " + result);
            helper.assertBlockPresent(Blocks.TNT, lit);
            helper.assertTrue(flint.getDamageValue() == 0, "flint and steel damaged");

            Blocks.TNT.wasExploded(level, abs, new net.minecraft.world.level.Explosion(level, null, abs.getX(), abs.getY(), abs.getZ(), 1.0F, false,
                net.minecraft.world.level.Explosion.BlockInteraction.KEEP));
            helper.assertTrue(primed(helper) == 0, "exploded TNT block made primed TNT with tnt_explodes off");
        });
        // Switch off: 1.21.1 behaviour, the rule is ignored.
        withRuleOff(helper, () -> withSwitchOff(() -> {
            helper.setBlock(new BlockPos(2, 2, 5), Blocks.TNT);
            helper.setBlock(new BlockPos(3, 2, 5), Blocks.REDSTONE_BLOCK);
            helper.assertBlockNotPresent(Blocks.TNT, new BlockPos(2, 2, 5));
            helper.assertTrue(primed(helper) == 1, "switch off: TNT primes as in 1.21.1");
        }));
        clearPrimed(helper);
        helper.succeed();
    }

    /** Rule off: primed TNT makes no explosion; a TNT minecart is not primed, and a primed one is removed without exploding. */
    @GameTest(template = BOX)
    public static void sulfur_e_primed_tnt_and_minecart_rule_off(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        withRuleOff(helper, () -> {
            Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 3.5));
            PrimedTnt tnt = new PrimedTnt(level, at.x, at.y, at.z, null);
            level.addFreshEntity(tnt);
            tnt.setFuse(1);
            tnt.tick();
            helper.assertTrue(tnt.isRemoved(), "primed TNT discarded at fuse 0");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 1, 3));

            MinecartTNT cart = EntityType.TNT_MINECART.create(level);
            cart.setPos(at.x, at.y, at.z);
            level.addFreshEntity(cart);
            cart.primeFuse();
            helper.assertTrue(cart.getFuse() == -1, "TNT minecart primed with tnt_explodes off: fuse " + cart.getFuse());
            cart.causeFallDamage(10.0F, 1.0F, level.damageSources().fall());
            helper.assertTrue(!cart.isRemoved(), "unprimed TNT minecart removed");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 1, 3));
            cart.discard();
        });
        MinecartTNT primedCart = EntityType.TNT_MINECART.create(level);
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 2.0, 3.5));
        primedCart.setPos(at.x, at.y, at.z);
        level.addFreshEntity(primedCart);
        primedCart.primeFuse();
        withRuleOff(helper, () -> {
            primedCart.causeFallDamage(10.0F, 1.0F, level.damageSources().fall());
            helper.assertTrue(primedCart.isRemoved(), "primed TNT minecart kept with tnt_explodes off");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 1, 3));
        });
        helper.succeed();
    }

    private static DispenserBlockEntity dispenser(GameTestHelper helper, BlockPos pos, Direction facing, ItemStack item) {
        helper.setBlock(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, facing));
        DispenserBlockEntity be = (DispenserBlockEntity) helper.getBlockEntity(pos);
        be.setItem(0, item);
        return be;
    }

    private static void pulse(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        helper.getLevel().getBlockState(abs).tick(helper.getLevel(), abs, helper.getLevel().getRandom());
    }

    /** Rule off: a TNT dispenser fails and keeps its TNT; a flint and steel dispenser leaves a TNT block and takes no damage. */
    @GameTest(template = BOX)
    public static void sulfur_e_dispensers_rule_off(GameTestHelper helper) {
        withRuleOff(helper, () -> {
            DispenserBlockEntity tnt = dispenser(helper, new BlockPos(1, 2, 1), Direction.EAST, new ItemStack(Items.TNT));
            pulse(helper, new BlockPos(1, 2, 1));
            helper.assertTrue(tnt.getItem(0).getCount() == 1, "TNT dispensed with tnt_explodes off");
            helper.assertTrue(primed(helper) == 0, "dispenser primed TNT with tnt_explodes off");

            DispenserBlockEntity flint = dispenser(helper, new BlockPos(1, 2, 5), Direction.EAST, new ItemStack(Items.FLINT_AND_STEEL));
            helper.setBlock(new BlockPos(2, 2, 5), Blocks.TNT);
            pulse(helper, new BlockPos(1, 2, 5));
            helper.assertBlockPresent(Blocks.TNT, new BlockPos(2, 2, 5));
            helper.assertTrue(flint.getItem(0).getDamageValue() == 0, "flint and steel damaged on a failed ignite");
        });
        clearPrimed(helper);
        helper.succeed();
    }

    /** Rule off: flint and steel does not prime a TNT sulfur cube; on, it does (VB's config stays on throughout). */
    @GameTest(template = BOX, timeoutTicks = 60)
    public static void sulfur_e_cube_rule(GameTestHelper helper) {
        SulfurCube cube = helper.spawn(ModEntityTypes.SULFUR_CUBE.get(), new Vec3(4.5, 2.0, 4.5));
        cube.setNoAi(true);
        cube.setSize(2, true);
        cube.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.TNT));
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(cube.canExplode(), "setup: TNT cube can explode");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            withRuleOff(helper, () -> {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
                cube.interact(player, InteractionHand.MAIN_HAND);
                helper.assertTrue(!cube.isPrimed(), "cube primed with tnt_explodes off");
            });
            cube.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(cube.isPrimed(), "cube not primed with tnt_explodes on");
            cube.discard();
            helper.succeed();
        });
    }

    /** Native FlintAndSteelDispenseItemBehavior#tryIgniteExplosiveEntities: a TNT cube in front is primed, no fire is placed. */
    @GameTest(template = BOX, timeoutTicks = 60)
    public static void sulfur_e_flint_dispenser_primes_cube(GameTestHelper helper) {
        SulfurCube cube = helper.spawn(ModEntityTypes.SULFUR_CUBE.get(), new Vec3(3.5, 2.0, 3.5));
        cube.setNoAi(true);
        cube.setSize(1, true);
        cube.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.TNT));
        helper.runAfterDelay(3, () -> {
            DispenserBlockEntity flint = dispenser(helper, new BlockPos(2, 2, 3), Direction.EAST, new ItemStack(Items.FLINT_AND_STEEL));
            pulse(helper, new BlockPos(2, 2, 3));
            helper.assertTrue(cube.isPrimed(), "dispenser flint and steel did not prime the cube");
            helper.assertBlockNotPresent(Blocks.FIRE, new BlockPos(3, 2, 3));
            helper.assertTrue(flint.getItem(0).getDamageValue() == 1, "flint and steel damage " + flint.getItem(0).getDamageValue());
            cube.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- AI-SLF-D1

    private static SulfurCube leashedCube(GameTestHelper helper, Vec3 pos, BlockPos fence) {
        helper.setBlock(fence, Blocks.OAK_FENCE);
        SulfurCube cube = helper.spawn(ModEntityTypes.SULFUR_CUBE.get(), pos);
        cube.setNoAi(true);
        cube.setSize(1, true);
        cube.setItemSlot(EquipmentSlot.BODY, new ItemStack(Items.DIRT));
        return cube;
    }

    @GameTest(template = BOX, timeoutTicks = 60)
    public static void sulfur_e_dispenser_shears_cut_leash_first(GameTestHelper helper) {
        BlockPos fence = new BlockPos(5, 2, 5);
        SulfurCube cube = leashedCube(helper, new Vec3(3.5, 2.0, 3.5), fence);
        helper.runAfterDelay(3, () -> {
            LeashFenceKnotEntity knot = LeashFenceKnotEntity.getOrCreateKnot(helper.getLevel(), helper.absolutePos(fence));
            cube.setLeashedTo(knot, true);
            helper.assertTrue(cube.isLeashed(), "setup: cube leashed");
            DispenserBlockEntity shears = dispenser(helper, new BlockPos(2, 2, 3), Direction.EAST, new ItemStack(Items.SHEARS));
            pulse(helper, new BlockPos(2, 2, 3));
            helper.assertTrue(!cube.isLeashed(), "first pulse did not cut the leash");
            helper.assertTrue(!cube.getItemBySlot(EquipmentSlot.BODY).isEmpty(), "first pulse sheared the block (native: leash first)");
            helper.assertTrue(shears.getItem(0).getDamageValue() == 1, "shears damage after the leash cut");
            pulse(helper, new BlockPos(2, 2, 3));
            helper.assertTrue(cube.getItemBySlot(EquipmentSlot.BODY).isEmpty(), "second pulse did not shear the block");
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).forEach(ItemEntity::discard);
            cube.discard();
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- TPHYS-BE01

    private static double nativeBounce(double gravity, double portion, double airDrag, double restitution) {
        return (portion * gravity + 0.5) * Mth.lerp(portion, 1.0, airDrag) * restitution;
    }

    @GameTest(template = BOX)
    public static void sulfur_e_native_block_bounce(GameTestHelper helper) {
        for (int x = 1; x <= 6; x++) {
            helper.setBlock(new BlockPos(x, 1, 2), Blocks.SLIME_BLOCK);
        }
        helper.setBlock(new BlockPos(2, 1, 5), Blocks.RED_BED.defaultBlockState()
            .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.EAST)
            .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        helper.setBlock(new BlockPos(3, 1, 5), Blocks.RED_BED.defaultBlockState()
            .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.EAST)
            .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        double portion = 0.1 / 0.5;
        ServerLevel level = helper.getLevel();

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2.1, 2.5));
        double zombieExpected = nativeBounce(zombie.getGravity(), portion, 0.98F, 1.0);
        drop(helper, zombie, new Vec3(2.5, 2.1, 2.5));
        near(helper, zombieExpected, zombie.getDeltaMovement().y, "zombie off slime");

        ItemEntity item = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.STONE));
        level.addFreshEntity(item);
        drop(helper, item, new Vec3(4.5, 2.1, 2.5));
        near(helper, nativeBounce(item.getGravity(), portion, 0.98F, 0.8F), item.getDeltaMovement().y, "item off slime");

        BlockPos bed = helper.absolutePos(new BlockPos(2, 1, 5));
        double bedTop = level.getBlockState(bed).getCollisionShape(level, bed).max(Direction.Axis.Y) + bed.getY();
        Zombie onBed = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(2.5, 2.1, 5.5));
        Vec3 bedStart = new Vec3(helper.absoluteVec(new Vec3(2.5, 0, 5.5)).x, bedTop + 0.1, helper.absoluteVec(new Vec3(2.5, 0, 5.5)).z);
        dropAbsolute(onBed, bedStart);
        near(helper, nativeBounce(onBed.getGravity(), portion, 0.98F, 0.75F), onBed.getDeltaMovement().y, "zombie off a bed");

        ParityConfig.NATIVE_BLOCK_BOUNCE.set(false);
        try {
            Zombie legacy = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(5.5, 2.1, 2.5));
            drop(helper, legacy, new Vec3(5.5, 2.1, 2.5));
            near(helper, 0.5, legacy.getDeltaMovement().y, "switch off: 1.21.1 slime bounce");
            legacy.discard();
        } finally {
            ParityConfig.NATIVE_BLOCK_BOUNCE.set(true);
        }
        zombie.discard();
        item.discard();
        onBed.discard();
        helper.succeed();
    }

    private static void drop(GameTestHelper helper, net.minecraft.world.entity.Entity entity, Vec3 relative) {
        dropAbsolute(entity, helper.absoluteVec(relative));
    }

    private static void dropAbsolute(net.minecraft.world.entity.Entity entity, Vec3 start) {
        entity.setPos(start.x, start.y, start.z);
        entity.setOnGround(false);
        entity.setDeltaMovement(0.0, -0.5, 0.0);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
    }

    private static void near(GameTestHelper helper, double expected, double actual, String what) {
        helper.assertTrue(Math.abs(expected - actual) <= 1.0E-6, what + ": expected " + expected + " but was " + actual);
    }
}
