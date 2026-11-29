package com.coolfreeze23.vbparity.systems.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-14: a synchronous port of the current game's {@code PlayerSpawnFinder}: no sky-light condition, at most 1024
 * candidates, and a spot is only accepted when the standard player box there has no block collision and no liquid
 * (native {@code noCollision(null, box, true)}); the height fix-up uses the same test.
 */
public final class RespawnSearch {
    private static final int ABSOLUTE_MAX_ATTEMPTS = 1024;

    private RespawnSearch() {
    }

    public static BlockPos findSpawn(ServerLevel level, BlockPos suggestion, int spawnRadius) {
        if (level.getServer().getWorldData().getGameType() == GameType.ADVENTURE) {
            return fixupSpawnHeight(level, suggestion);
        }
        int radius = Math.max(0, spawnRadius);
        int distToBorder = Mth.floor(level.getWorldBorder().getDistanceToBorder(suggestion.getX(), suggestion.getZ()));
        if (distToBorder < radius) {
            radius = distToBorder;
        }
        if (distToBorder <= 1) {
            radius = 1;
        }
        long side = radius * 2L + 1L;
        int candidateCount = (int) Math.min(ABSOLUTE_MAX_ATTEMPTS, side * side);
        int coprime = candidateCount <= 16 ? candidateCount - 1 : 17;
        int offset = RandomSource.create().nextInt(candidateCount);
        for (int index = 0; index < candidateCount; index++) {
            int value = (offset + coprime * index) % candidateCount;
            int deltaX = value % (radius * 2 + 1);
            int deltaZ = value / (radius * 2 + 1);
            BlockPos pos = levelRespawnPos(level, suggestion.getX() + deltaX - radius, suggestion.getZ() + deltaZ - radius);
            if (pos != null && noCollisionNoLiquid(level, pos)) {
                return pos;
            }
        }
        return fixupSpawnHeight(level, suggestion);
    }

    static BlockPos fixupSpawnHeight(LevelReader level, BlockPos spawnPos) {
        BlockPos.MutableBlockPos pos = spawnPos.mutable();
        while (!noCollisionNoLiquid(level, pos) && pos.getY() < level.getMaxBuildHeight() - 1) {
            pos.move(Direction.UP);
        }
        pos.move(Direction.DOWN);
        while (noCollisionNoLiquid(level, pos) && pos.getY() > level.getMinBuildHeight()) {
            pos.move(Direction.DOWN);
        }
        pos.move(Direction.UP);
        return pos.immutable();
    }

    public static boolean noCollisionNoLiquid(LevelReader level, BlockPos pos) {
        AABB box = EntityType.PLAYER.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos));
        return level.noCollision(null, box) && !level.containsAnyLiquid(box);
    }

    /** Same as 1.21.1 {@code PlayerRespawnLogic.getOverworldRespawnPos} and native {@code getLevelRespawnPos}. */
    @Nullable
    static BlockPos levelRespawnPos(ServerLevel level, int x, int z) {
        boolean caveWorld = level.dimensionType().hasCeiling();
        LevelChunk chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        int topY = caveWorld ? level.getChunkSource().getGenerator().getSpawnHeight(level) : chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x & 15, z & 15);
        if (topY < level.getMinBuildHeight()) {
            return null;
        }
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        if (surface <= topY && surface > chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15)) {
            return null;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = topY + 1; y >= level.getMinBuildHeight(); y--) {
            pos.set(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) {
                break;
            }
            if (Block.isFaceFull(state.getCollisionShape(level, pos), Direction.UP)) {
                return pos.above().immutable();
            }
        }
        return null;
    }
}
