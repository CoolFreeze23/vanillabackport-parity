package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import com.coolfreeze23.vbparity.lclient.client.NativeMovingBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.PistonHeadRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native 26.2 moving-block rendering for piston-moved blocks (switch native_block_entity_renderers); see NativeMovingBlock. */
@Mixin(PistonHeadRenderer.class)
public abstract class PistonHeadRendererNativeMixin {
    /** Native PistonHeadRenderer.extractRenderState: both moving blocks take the biome at the piston head position. */
    @Unique
    private BlockPos vbp$headPos = BlockPos.ZERO;

    @Inject(
        method = "render(Lnet/minecraft/world/level/block/piston/PistonMovingBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at = @At("HEAD")
    )
    private void vbp$headPos(PistonMovingBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        this.vbp$headPos = be.getBlockPos().relative(be.getMovementDirection().getOpposite());
    }

    @WrapOperation(
        method = "renderBlock",
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/client/ClientHooks;renderPistonMovedBlocks(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;ZILnet/minecraft/client/renderer/block/BlockRenderDispatcher;)V")
    )
    private void vbp$nativeMovingBlock(BlockPos pos, BlockState state, PoseStack pose, MultiBufferSource buffers, Level level, boolean checkSides,
                                       int overlay, BlockRenderDispatcher blockRenderer, Operation<Void> original) {
        if (!LClient.blockEntityRenderers()) {
            original.call(pos, state, pose, buffers, level, checkSides, overlay, blockRenderer);
            return;
        }
        NativeMovingBlock.render(pos, state, pose, buffers, level, this.vbp$headPos, overlay, blockRenderer);
    }
}
