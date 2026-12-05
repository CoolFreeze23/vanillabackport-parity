package com.coolfreeze23.vbparity.fblocks;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Iterator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Native 26.2 block details (FIN-BLOCKS-*, FIN-ITEMS-02); used by the fblocks mixins. */
public final class FBlocks {
    /** FIN-BLOCKS-08: native CandleBlock.PARTICLE_OFFSETS, exact 1/16 steps. */
    private static final Int2ObjectMap<List<Vec3>> CANDLE_OFFSETS = makeCandleOffsets();

    private FBlocks() {
    }

    public static boolean on(ModConfigSpec.BooleanValue sw) {
        return VBlocks.on(sw);
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-01 honey slide

    /** Native HoneyBlock.getOldDeltaY: the motion before this tick's gravity and drag. */
    public static double honeyOldDeltaY(double deltaY) {
        return deltaY / 0.98F + 0.08;
    }

    /** Native HoneyBlock.getNewDeltaY: a pre-gravity motion with this tick's gravity and drag applied. */
    public static double honeyNewDeltaY(double deltaY) {
        return (deltaY - 0.08) * 0.98F;
    }

    /** Native HoneyBlock.isSlidingDown. */
    public static boolean honeyIsSlidingDown(BlockPos pos, Entity entity) {
        if (entity.onGround()) {
            return false;
        } else if (entity.getY() > pos.getY() + 0.9375 - 1.0E-7) {
            return false;
        } else if (honeyOldDeltaY(entity.getDeltaMovement().y) >= -0.08) {
            return false;
        } else {
            double dx = Math.abs(pos.getX() + 0.5 - entity.getX());
            double dz = Math.abs(pos.getZ() + 0.5 - entity.getZ());
            double overlapDistance = 0.4375 + entity.getBbWidth() / 2.0F;
            return dx + 1.0E-7 > overlapDistance || dz + 1.0E-7 > overlapDistance;
        }
    }

    /** Native HoneyBlock.doSlideMovement. */
    public static void honeyDoSlideMovement(Entity entity) {
        Vec3 deltaMovement = entity.getDeltaMovement();
        if (honeyOldDeltaY(entity.getDeltaMovement().y) < -0.13) {
            double horizontalReductionFactor = -0.05 / honeyOldDeltaY(entity.getDeltaMovement().y);
            entity.setDeltaMovement(new Vec3(deltaMovement.x * horizontalReductionFactor, honeyNewDeltaY(-0.05), deltaMovement.z * horizontalReductionFactor));
        } else {
            entity.setDeltaMovement(new Vec3(deltaMovement.x, honeyNewDeltaY(-0.05), deltaMovement.z));
        }

        entity.resetFallDistance();
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-04 sculk cursor range

    /** Native ChargeCursor.isPosUnreasonable: more than 1024 blocks (chessboard) from the catalyst. */
    public static boolean sculkCursorUnreasonable(BlockPos cursor, BlockPos origin) {
        int dx = Math.abs(cursor.getX() - origin.getX());
        int dy = Math.abs(cursor.getY() - origin.getY());
        int dz = Math.abs(cursor.getZ() - origin.getZ());
        return Math.max(dx, Math.max(dy, dz)) > 1024;
    }

    /**
     * Native updateCursors neither updates nor keeps unreasonable cursors and sends no event for them; dropping them
     * before the 1.21.1 loop has the same result, since a skipped cursor touches nothing else.
     */
    public static void dropUnreasonableCursors(List<SculkSpreader.ChargeCursor> cursors, BlockPos origin) {
        Iterator<SculkSpreader.ChargeCursor> it = cursors.iterator();
        while (it.hasNext()) {
            if (sculkCursorUnreasonable(it.next().getPos(), origin)) {
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-05 section counts

    /** Native recalcBlockCounts nonEmptyBlockCount: every non-empty block state once (fluids not added again). */
    public static int countNonEmptyBlocks(PalettedContainer<BlockState> states) {
        int[] count = {0};
        states.count((state, n) -> {
            if (!state.isEmpty()) {
                count[0] += n;
            }
        });
        return count[0];
    }

    // ------------------------------------------------------------------ FIN-BLOCKS-08 candle offsets

    public static List<Vec3> candleOffsets(int candles) {
        return CANDLE_OFFSETS.get(candles);
    }

    private static Int2ObjectMap<List<Vec3>> makeCandleOffsets() {
        Int2ObjectMap<List<Vec3>> map = new Int2ObjectOpenHashMap<>(4);
        map.defaultReturnValue(List.of());
        map.put(1, List.of(new Vec3(8.0, 8.0, 8.0).scale(0.0625)));
        map.put(2, List.of(new Vec3(6.0, 7.0, 8.0).scale(0.0625), new Vec3(10.0, 8.0, 7.0).scale(0.0625)));
        map.put(3, List.of(new Vec3(8.0, 5.0, 10.0).scale(0.0625), new Vec3(6.0, 7.0, 8.0).scale(0.0625), new Vec3(9.0, 8.0, 7.0).scale(0.0625)));
        map.put(4, List.of(
            new Vec3(7.0, 5.0, 9.0).scale(0.0625),
            new Vec3(10.0, 7.0, 9.0).scale(0.0625),
            new Vec3(6.0, 7.0, 6.0).scale(0.0625),
            new Vec3(9.0, 8.0, 6.0).scale(0.0625)));
        return Int2ObjectMaps.unmodifiable(map);
    }

    /** Switch reads, so mixins stay free of config details. */
    public static boolean insidePath() {
        return on(ParityConfig.NATIVE_INSIDE_BLOCK_PATH);
    }
}
