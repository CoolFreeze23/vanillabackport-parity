package com.coolfreeze23.vbparity.lclient.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.jetbrains.annotations.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Native 26.2 MovingBlockRenderState + MovingBlockFeatureRenderer for blocks moved by a piston: the block is the only
 * block of its world (every neighbour reads as air, so no neighbour darkens its ambient occlusion), its tint comes from
 * the single biome at the piston head's position (no biome blending), light and shading come from the real level, and
 * no face is culled (ModelBlockRenderer built with cull = false; 1.21.1 culled the faces of the extended base against
 * its real neighbours).
 */
public final class NativeMovingBlock implements BlockAndTintGetter {
    private final Level level;
    private final BlockPos blockPos;
    private final BlockState blockState;
    @Nullable
    private final Holder<Biome> biome;

    private NativeMovingBlock(Level level, BlockPos blockPos, BlockState blockState, @Nullable Holder<Biome> biome) {
        this.level = level;
        this.blockPos = blockPos.immutable();
        this.blockState = blockState;
        this.biome = biome;
    }

    /** Same loop as NeoForge's ClientHooks.renderPistonMovedBlocks, on the native single-block world and without culling. */
    public static void render(BlockPos pos, BlockState state, PoseStack poseStack, MultiBufferSource buffers, Level level, BlockPos headPos,
                              int overlay, BlockRenderDispatcher blockRenderer) {
        NativeMovingBlock world = new NativeMovingBlock(level, pos, state, level.getBiome(headPos));
        BakedModel model = blockRenderer.getBlockModel(state);
        long seed = state.getSeed(pos);
        for (RenderType renderType : model.getRenderTypes(state, RandomSource.create(seed), ModelData.EMPTY)) {
            VertexConsumer consumer = buffers.getBuffer(RenderTypeHelper.getMovingBlockRenderType(renderType));
            blockRenderer.getModelRenderer().tesselateBlock(world, model, state, pos, poseStack, consumer, false, RandomSource.create(), seed, overlay,
                ModelData.EMPTY, renderType);
        }
    }

    @Override
    public float getShade(Direction direction, boolean shade) {
        return this.level.getShade(direction, shade);
    }

    @Override
    public float getShade(float normalX, float normalY, float normalZ, boolean shade) {
        return this.level.getShade(normalX, normalY, normalZ, shade);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.level.getLightEngine();
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        return this.biome == null ? -1 : resolver.getColor(this.biome.value(), pos.getX(), pos.getZ());
    }

    @Nullable
    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return pos.equals(this.blockPos) ? this.blockState : Blocks.AIR.defaultBlockState();
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight() {
        return 1;
    }

    @Override
    public int getMinBuildHeight() {
        return this.blockPos.getY();
    }
}
