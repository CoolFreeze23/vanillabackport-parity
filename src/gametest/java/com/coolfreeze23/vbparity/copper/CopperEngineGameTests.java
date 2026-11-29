package com.coolfreeze23.vbparity.copper;

import com.blackgear.vanillabackport.common.level.blocks.CopperGolemStatueBlock;
import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.coolfreeze23.vbparity.VBParity;
import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engine round: TBLK-152 copper golem statue comparator updates (native LevelChunk#setBlockState rules). */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class CopperEngineGameTests {
    private static int count(Runnable action) {
        StatueSignals.probe = 0;
        try {
            action.run();
            return StatueSignals.probe;
        } finally {
            StatueSignals.probe = -1;
        }
    }

    @GameTest(template = "copper_small")
    public static void copper_e_statue_comparator_updates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 2, 4));
        BlockState statue = ModBlocks.COPPER_GOLEM_STATUE.get().defaultBlockState();

        level.setBlock(pos, statue, 3);
        int removed = count(() -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3));
        helper.assertTrue(removed == 1, "removal with flags 3 sent " + removed + " comparator updates (native 1)");

        level.setBlock(pos, statue, 3);
        int silent = count(() -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
        helper.assertTrue(silent == 0, "removal with flags 2 sent " + silent + " comparator updates (native 0)");

        level.setBlock(pos, statue, 3);
        BlockState sitting = statue.setValue(CopperGolemStatueBlock.POSE, CopperGolemStatueBlock.Pose.SITTING);
        int pose = count(() -> level.setBlock(pos, sitting, 3));
        helper.assertTrue(pose == 1, "pose change sent " + pose + " comparator updates (native 1)");

        BlockState exposed = ModBlocks.EXPOSED_COPPER_GOLEM_STATUE.get().defaultBlockState();
        int weathered = count(() -> level.setBlock(pos, exposed, 3));
        helper.assertTrue(weathered == 2, "statue-to-statue change sent " + weathered + " comparator updates (native 2)");
        helper.assertTrue(level.getBlockEntity(pos) != null, "statue block entity lost on weathering");
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        helper.succeed();
    }
}
