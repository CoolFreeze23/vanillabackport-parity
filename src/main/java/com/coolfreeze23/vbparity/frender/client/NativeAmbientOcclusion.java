package com.coolfreeze23.vbparity.frender.client;

import com.coolfreeze23.vbparity.frender.mixin.client.ModelBlockRendererCacheAccessor;
import com.coolfreeze23.vbparity.frender.mixin.client.ModelBlockRendererCacheInvoker;
import java.util.BitSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * FIN-RENDER-03: the current game's smooth lighting for one quad face (BlockModelLighter.prepareQuadAmbientOcclusion),
 * written into 1.21.1's AmbientOcclusionFace arrays. Differences to NeoForge 1.21.1: the four side corners are tested for
 * occlusion one layer out ({@code .move(direction)}, Mojang's sampling that NeoForge's MC-43968 patch removed), the
 * corner-1 diagonals fall back to corner 0's values, light is blended with LightCoordsUtil.smoothBlend (a neighbour with
 * no sky light takes the centre's sky light) and partial faces clamp their shade to 0..1. The adjacency tables are the
 * shared ModelBlockRenderer/BlockModelLighter ones (identical in both versions).
 */
public final class NativeAmbientOcclusion {
    private static final Direction D = Direction.DOWN;
    private static final Direction U = Direction.UP;
    private static final Direction N = Direction.NORTH;
    private static final Direction S = Direction.SOUTH;
    private static final Direction W = Direction.WEST;
    private static final Direction E = Direction.EAST;
    /** AdjacencyInfo.corners by face (get3DDataValue order: down, up, north, south, west, east). */
    private static final Direction[][] CORNERS = {
        {W, E, N, S}, {E, W, N, S}, {U, D, E, W}, {W, E, D, U}, {U, D, N, S}, {D, U, N, S}
    };
    /** AdjacencyInfo.vert0..3Weights as shape indices (SizeInfo: direction + 6 when flipped). */
    private static final int[][][] WEIGHTS = {
        {{10, 3, 10, 9, 4, 9, 4, 3}, {10, 2, 10, 8, 4, 8, 4, 2}, {11, 2, 11, 8, 5, 8, 5, 2}, {11, 3, 11, 9, 5, 9, 5, 3}},
        {{5, 3, 5, 9, 11, 9, 11, 3}, {5, 2, 5, 8, 11, 8, 11, 2}, {4, 2, 4, 8, 10, 8, 10, 2}, {4, 3, 4, 9, 10, 9, 10, 3}},
        {{1, 10, 1, 4, 7, 4, 7, 10}, {1, 11, 1, 5, 7, 5, 7, 11}, {0, 11, 0, 5, 6, 5, 6, 11}, {0, 10, 0, 4, 6, 4, 6, 10}},
        {{1, 10, 7, 10, 7, 4, 1, 4}, {0, 10, 6, 10, 6, 4, 0, 4}, {0, 11, 6, 11, 6, 5, 0, 5}, {1, 11, 7, 11, 7, 5, 1, 5}},
        {{1, 3, 1, 9, 7, 9, 7, 3}, {1, 2, 1, 8, 7, 8, 7, 2}, {0, 2, 0, 8, 6, 8, 6, 2}, {0, 3, 0, 9, 6, 9, 6, 3}},
        {{6, 3, 6, 9, 0, 9, 0, 3}, {6, 2, 6, 8, 0, 8, 0, 2}, {7, 2, 7, 8, 1, 8, 1, 2}, {7, 3, 7, 9, 1, 9, 1, 3}}
    };
    /** AmbientVertexRemap vert0..3 by face. */
    private static final int[][] REMAP = {{0, 1, 2, 3}, {2, 3, 0, 1}, {3, 0, 1, 2}, {0, 1, 2, 3}, {3, 0, 1, 2}, {1, 2, 3, 0}};

    private NativeAmbientOcclusion() {
    }

    /**
     * @param shape      1.21.1's face shape array (12 entries, SizeInfo order)
     * @param shapeFlags bit 0: the face lies on the block boundary (native faceCubic); bit 1: the face is partial
     */
    public static void calculate(BlockAndTintGetter level, BlockState state, BlockPos centerPosition, Direction direction, float[] shape,
                                 BitSet shapeFlags, boolean shade, float[] brightness, int[] lightmap) {
        ModelBlockRendererCacheInvoker cache = (ModelBlockRendererCacheInvoker) ModelBlockRendererCacheAccessor.vbp$cache().get();
        boolean faceCubic = shapeFlags.get(0);
        boolean facePartial = shapeFlags.get(1);
        int face = direction.get3DDataValue();
        Direction[] corners = CORNERS[face];
        BlockPos basePosition = faceCubic ? centerPosition.relative(direction) : centerPosition;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        pos.setWithOffset(basePosition, corners[0]);
        BlockState state0 = level.getBlockState(pos);
        int light0 = cache.vbp$lightColor(state0, level, pos);
        float shade0 = cache.vbp$shadeBrightness(state0, level, pos);
        pos.setWithOffset(basePosition, corners[1]);
        BlockState state1 = level.getBlockState(pos);
        int light1 = cache.vbp$lightColor(state1, level, pos);
        float shade1 = cache.vbp$shadeBrightness(state1, level, pos);
        pos.setWithOffset(basePosition, corners[2]);
        BlockState state2 = level.getBlockState(pos);
        int light2 = cache.vbp$lightColor(state2, level, pos);
        float shade2 = cache.vbp$shadeBrightness(state2, level, pos);
        pos.setWithOffset(basePosition, corners[3]);
        BlockState state3 = level.getBlockState(pos);
        int light3 = cache.vbp$lightColor(state3, level, pos);
        float shade3 = cache.vbp$shadeBrightness(state3, level, pos);
        BlockState corner0 = level.getBlockState(pos.setWithOffset(basePosition, corners[0]).move(direction));
        boolean translucent0 = !corner0.isViewBlocking(level, pos) || corner0.getLightBlock(level, pos) == 0;
        BlockState corner1 = level.getBlockState(pos.setWithOffset(basePosition, corners[1]).move(direction));
        boolean translucent1 = !corner1.isViewBlocking(level, pos) || corner1.getLightBlock(level, pos) == 0;
        BlockState corner2 = level.getBlockState(pos.setWithOffset(basePosition, corners[2]).move(direction));
        boolean translucent2 = !corner2.isViewBlocking(level, pos) || corner2.getLightBlock(level, pos) == 0;
        BlockState corner3 = level.getBlockState(pos.setWithOffset(basePosition, corners[3]).move(direction));
        boolean translucent3 = !corner3.isViewBlocking(level, pos) || corner3.getLightBlock(level, pos) == 0;
        float shadeCorner02;
        int lightCorner02;
        if (!translucent2 && !translucent0) {
            shadeCorner02 = shade0;
            lightCorner02 = light0;
        } else {
            pos.setWithOffset(basePosition, corners[0]).move(corners[2]);
            BlockState state02 = level.getBlockState(pos);
            shadeCorner02 = cache.vbp$shadeBrightness(state02, level, pos);
            lightCorner02 = cache.vbp$lightColor(state02, level, pos);
        }

        float shadeCorner03;
        int lightCorner03;
        if (!translucent3 && !translucent0) {
            shadeCorner03 = shade0;
            lightCorner03 = light0;
        } else {
            pos.setWithOffset(basePosition, corners[0]).move(corners[3]);
            BlockState state03 = level.getBlockState(pos);
            shadeCorner03 = cache.vbp$shadeBrightness(state03, level, pos);
            lightCorner03 = cache.vbp$lightColor(state03, level, pos);
        }

        float shadeCorner12;
        int lightCorner12;
        if (!translucent2 && !translucent1) {
            shadeCorner12 = shade0;
            lightCorner12 = light0;
        } else {
            pos.setWithOffset(basePosition, corners[1]).move(corners[2]);
            BlockState state12 = level.getBlockState(pos);
            shadeCorner12 = cache.vbp$shadeBrightness(state12, level, pos);
            lightCorner12 = cache.vbp$lightColor(state12, level, pos);
        }

        float shadeCorner13;
        int lightCorner13;
        if (!translucent3 && !translucent1) {
            shadeCorner13 = shade0;
            lightCorner13 = light0;
        } else {
            pos.setWithOffset(basePosition, corners[1]).move(corners[3]);
            BlockState state13 = level.getBlockState(pos);
            shadeCorner13 = cache.vbp$shadeBrightness(state13, level, pos);
            lightCorner13 = cache.vbp$lightColor(state13, level, pos);
        }

        int lightCenter = cache.vbp$lightColor(state, level, centerPosition);
        pos.setWithOffset(centerPosition, direction);
        BlockState nextState = level.getBlockState(pos);
        if (faceCubic || !nextState.isSolidRender(level, pos)) {
            lightCenter = cache.vbp$lightColor(nextState, level, pos);
        }

        float shadeCenter = faceCubic
            ? cache.vbp$shadeBrightness(level.getBlockState(basePosition), level, basePosition)
            : cache.vbp$shadeBrightness(level.getBlockState(centerPosition), level, centerPosition);
        int[] remap = REMAP[face];
        if (facePartial) {
            int[][] weights = WEIGHTS[face];
            float tempShade1 = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
            float tempShade2 = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
            float tempShade3 = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
            float tempShade4 = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;
            int tc1 = smoothBlend(light3, light0, lightCorner03, lightCenter);
            int tc2 = smoothBlend(light2, light0, lightCorner02, lightCenter);
            int tc3 = smoothBlend(light2, light1, lightCorner12, lightCenter);
            int tc4 = smoothBlend(light3, light1, lightCorner13, lightCenter);
            for (int v = 0; v < 4; v++) {
                int[] w = weights[v];
                float w01 = shape[w[0]] * shape[w[1]];
                float w23 = shape[w[2]] * shape[w[3]];
                float w45 = shape[w[4]] * shape[w[5]];
                float w67 = shape[w[6]] * shape[w[7]];
                brightness[remap[v]] = Math.clamp(tempShade1 * w01 + tempShade2 * w23 + tempShade3 * w45 + tempShade4 * w67, 0.0F, 1.0F);
                lightmap[remap[v]] = smoothWeightedBlend(tc1, tc2, tc3, tc4, w01, w23, w45, w67);
            }
        } else {
            lightmap[remap[0]] = smoothBlend(light3, light0, lightCorner03, lightCenter);
            lightmap[remap[1]] = smoothBlend(light2, light0, lightCorner02, lightCenter);
            lightmap[remap[2]] = smoothBlend(light2, light1, lightCorner12, lightCenter);
            lightmap[remap[3]] = smoothBlend(light3, light1, lightCorner13, lightCenter);
            brightness[remap[0]] = (shade3 + shade0 + shadeCorner03 + shadeCenter) * 0.25F;
            brightness[remap[1]] = (shade2 + shade0 + shadeCorner02 + shadeCenter) * 0.25F;
            brightness[remap[2]] = (shade2 + shade1 + shadeCorner12 + shadeCenter) * 0.25F;
            brightness[remap[3]] = (shade3 + shade1 + shadeCorner13 + shadeCenter) * 0.25F;
        }

        float directionalShade = level.getShade(direction, shade);
        for (int i = 0; i < brightness.length; i++) {
            brightness[i] = brightness[i] * directionalShade;
        }
    }

    private static int sky(int packed) {
        return packed >> 20 & 15;
    }

    private static int block(int packed) {
        return packed >> 4 & 15;
    }

    /** Native LightCoordsUtil.smoothBlend. */
    public static int smoothBlend(int neighbor1, int neighbor2, int neighbor3, int center) {
        if (sky(center) > 2 || block(center) > 2) {
            if (neighbor1 == 0) {
                neighbor1 = center;
            } else if (sky(neighbor1) == 0) {
                neighbor1 |= center & 0xFF0000;
            }

            if (neighbor2 == 0) {
                neighbor2 = center;
            } else if (sky(neighbor2) == 0) {
                neighbor2 |= center & 0xFF0000;
            }

            if (neighbor3 == 0) {
                neighbor3 = center;
            } else if (sky(neighbor3) == 0) {
                neighbor3 |= center & 0xFF0000;
            }
        }

        return neighbor1 + neighbor2 + neighbor3 + center >> 2 & 16711935;
    }

    /** Native LightCoordsUtil.smoothWeightedBlend. */
    public static int smoothWeightedBlend(int coords1, int coords2, int coords3, int coords4, float weight1, float weight2, float weight3, float weight4) {
        int sky = (int) ((coords1 >> 16 & 0xFF) * weight1 + (coords2 >> 16 & 0xFF) * weight2 + (coords3 >> 16 & 0xFF) * weight3 + (coords4 >> 16 & 0xFF) * weight4);
        int block = (int) ((coords1 & 0xFF) * weight1 + (coords2 & 0xFF) * weight2 + (coords3 & 0xFF) * weight3 + (coords4 & 0xFF) * weight4);
        return block & 0xFF | (sky & 0xFF) << 16;
    }
}
