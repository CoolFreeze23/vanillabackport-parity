package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockAgeProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-S02: the ruined-portal age processor copies the replaced block's properties onto the mossy block, as native
 * {@code withPropertiesOf}: top and double slabs stay top and double, walls and stairs keep waterlogging and shape.
 * 1.21.1 placed a default (bottom) slab and wall. Same draws; only the resulting state changes.
 */
@Mixin(BlockAgeProcessor.class)
public abstract class BlockAgeProcessorMixin {
    @ModifyExpressionValue(method = "processBlock", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/BlockAgeProcessor;maybeReplaceSlab(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vbp$slab(BlockState replaced, @Local(argsOnly = true, ordinal = 1) StructureTemplate.StructureBlockInfo relative) {
        return replaced == null || !ParityConfig.on(ParityConfig.NATIVE_BLOCK_AGE) ? replaced : replaced.getBlock().withPropertiesOf(relative.state());
    }

    @ModifyExpressionValue(method = "processBlock", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/BlockAgeProcessor;maybeReplaceWall(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vbp$wall(BlockState replaced, @Local(argsOnly = true, ordinal = 1) StructureTemplate.StructureBlockInfo relative) {
        return replaced == null || !ParityConfig.on(ParityConfig.NATIVE_BLOCK_AGE) ? replaced : replaced.getBlock().withPropertiesOf(relative.state());
    }

    /** Native: {@code MOSSY_STONE_BRICK_STAIRS.withPropertiesOf(state)}; the slab alternatives stay default states. */
    @ModifyExpressionValue(method = "processBlock", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/BlockAgeProcessor;maybeReplaceStairs(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState vbp$stairs(BlockState replaced, @Local(argsOnly = true, ordinal = 1) StructureTemplate.StructureBlockInfo relative) {
        if (replaced == null || !replaced.is(Blocks.MOSSY_STONE_BRICK_STAIRS) || !(replaced.getBlock() instanceof StairBlock)
            || !ParityConfig.on(ParityConfig.NATIVE_BLOCK_AGE)) {
            return replaced;
        }
        return Blocks.MOSSY_STONE_BRICK_STAIRS.withPropertiesOf(relative.state());
    }
}
