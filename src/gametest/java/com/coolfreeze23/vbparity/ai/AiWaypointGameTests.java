package com.coolfreeze23.vbparity.ai;

import static com.coolfreeze23.vbparity.ai.AiTestUtil.check;
import static com.coolfreeze23.vbparity.ai.AiTestUtil.still;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Native path following: the next node is reached by the block-centre test (node + 0.5), also for wide mobs. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class AiWaypointGameTests {
    private static final String SMALL = "mayhem_small";

    /** Follows a one-node path once with the golem 1.25 east of the node corner; returns whether the node was passed. */
    private static boolean advancesFrom(GameTestHelper helper, IronGolem golem, boolean nativeOn) {
        boolean previous = ParityConfig.NATIVE_FLOAT_CONSTANTS.get();
        ParityConfig.NATIVE_FLOAT_CONSTANTS.set(nativeOn);
        try {
            BlockPos node = helper.absolutePos(new BlockPos(2, 2, 2));
            golem.setPos(node.getX() + 1.25, node.getY(), node.getZ() + 0.5);
            Path path = new Path(new ArrayList<>(List.of(new Node(node.getX(), node.getY(), node.getZ()))), node, true);
            PathNavigation nav = golem.getNavigation();
            nav.stop();
            nav.moveTo(path, 1.0);
            check(nav.getPath() == path && path.getNextNodeIndex() == 0, "test setup: path not taken");
            AiTestUtil.invoke(nav, PathNavigation.class, "followThePath", new Class<?>[0]);
            return path.getNextNodeIndex() > 0;
        } finally {
            ParityConfig.NATIVE_FLOAT_CONSTANTS.set(previous);
        }
    }

    @GameTest(template = SMALL, timeoutTicks = 40)
    public static void ai_wide_mob_waypoint_block_centre(GameTestHelper helper) {
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, new Vec3(3.5, 2, 2.5));
        helper.runAfterDelay(2, () -> {
            // waypoint distance 0.7 for a 1.4-wide golem; 0.75 from the block centre, 0.25 from node + 1.0
            check(!advancesFrom(helper, golem, true), "native: a golem 0.75 from the node's block centre has not reached it");
            check(advancesFrom(helper, golem, false), "switch off: the wide-mob centre (node + 1.0) counts the golem as there");
            helper.succeed();
        });
    }

    @GameTest(template = SMALL, timeoutTicks = 40)
    public static void ai_wall_and_gate_tall_support_get_on_pos(GameTestHelper helper) {
        BlockPos wallRel = new BlockPos(2, 2, 2);
        BlockPos wallAbs = helper.absolutePos(wallRel);
        helper.setBlock(wallRel, Blocks.COBBLESTONE_WALL);
        // Mob standing on top of the 1.5-tall wall collision box (y = wallY + 1.5)
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, new Vec3(2.5, 3.5, 2.5));
        golem.mainSupportingBlockPos = java.util.Optional.of(wallAbs);
        helper.runAfterDelay(2, () -> {
            golem.setPos(wallAbs.getX() + 0.5, wallAbs.getY() + 1.51, wallAbs.getZ() + 0.5);
            golem.mainSupportingBlockPos = java.util.Optional.of(wallAbs);
            boolean prev = ParityConfig.NATIVE_WALL_GATE_SUPPORT.get();
            try {
                ParityConfig.NATIVE_WALL_GATE_SUPPORT.set(true);
                BlockPos onNative = golem.getBlockPosBelowThatAffectsMyMovement();
                check(wallAbs.equals(onNative), "native: wall remains supporting block for movement query, got " + onNative + " vs " + wallAbs);

                ParityConfig.NATIVE_WALL_GATE_SUPPORT.set(false);
                BlockPos onOld = golem.getBlockPosBelowThatAffectsMyMovement();
                check(!wallAbs.equals(onOld), "switch off: NeoForge falls through to block below wall, got " + onOld);

                helper.setBlock(wallRel, Blocks.OAK_FENCE_GATE);
                ParityConfig.NATIVE_WALL_GATE_SUPPORT.set(true);
                BlockPos gateNative = golem.getBlockPosBelowThatAffectsMyMovement();
                check(wallAbs.equals(gateNative), "native: fence gate remains supporting block for movement query, got " + gateNative);
            } finally {
                ParityConfig.NATIVE_WALL_GATE_SUPPORT.set(prev);
            }
            helper.succeed();
        });
    }
}
