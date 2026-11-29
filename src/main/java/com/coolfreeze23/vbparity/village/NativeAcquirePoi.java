package com.coolfreeze23.vbparity.village;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.DebugPackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.AcquirePoi;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import org.apache.commons.lang3.mutable.MutableLong;

/**
 * PAS-VB-02: native (26.2) {@code AcquirePoi.create} with its {@code validPoi} test. A line copy of 1.21.1's
 * {@code AcquirePoi.create} (same random draws, same retry markers) with native's
 * {@code .filter(p -> validPoi.test(level, p.getSecond()))} after {@code .limit(5L)}.
 */
public final class NativeAcquirePoi {
    private NativeAcquirePoi() {
    }

    /** Native {@code VillagerGoalPackages.validateBedPoi}: a bed nobody sleeps in. */
    public static boolean validateBedPoi(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.BEDS) && !state.getValue(BedBlock.OCCUPIED);
    }

    public static BehaviorControl<PathfinderMob> create(Predicate<Holder<PoiType>> acquirablePois, MemoryModuleType<GlobalPos> acquiringMemory,
                                                        boolean onlyIfAdult, Optional<Byte> entityEventId,
                                                        BiPredicate<ServerLevel, BlockPos> validPoi) {
        MutableLong nextScheduledStart = new MutableLong(0L);
        Long2ObjectMap<JitteredLinearRetry> batchCache = new Long2ObjectOpenHashMap<>();
        OneShot<PathfinderMob> acquire = BehaviorBuilder.<PathfinderMob>create(i -> i.group(i.absent(acquiringMemory))
            .apply(i, toAcquire -> (level, body, timestamp) -> {
                if (onlyIfAdult && body.isBaby()) {
                    return false;
                } else if (nextScheduledStart.getValue() == 0L) {
                    nextScheduledStart.setValue(level.getGameTime() + (long) level.random.nextInt(20));
                    return false;
                } else if (level.getGameTime() < nextScheduledStart.getValue()) {
                    return false;
                } else {
                    nextScheduledStart.setValue(timestamp + 20L + (long) level.getRandom().nextInt(20));
                    PoiManager poiManager = level.getPoiManager();
                    batchCache.long2ObjectEntrySet().removeIf(e -> !e.getValue().isStillValid(timestamp));
                    Predicate<BlockPos> cacheTest = pos -> {
                        JitteredLinearRetry retry = batchCache.get(pos.asLong());
                        if (retry == null) {
                            return true;
                        } else if (!retry.shouldRetry(timestamp)) {
                            return false;
                        } else {
                            retry.markAttempt(timestamp);
                            return true;
                        }
                    };
                    Set<Pair<Holder<PoiType>, BlockPos>> pois = poiManager
                        .findAllClosestFirstWithType(acquirablePois, cacheTest, body.blockPosition(), 48, PoiManager.Occupancy.HAS_SPACE)
                        .limit(5L)
                        .filter(p -> validPoi.test(level, p.getSecond()))
                        .collect(Collectors.toSet());
                    Path path = AcquirePoi.findPathToPois(body, pois);
                    if (path != null && path.canReach()) {
                        BlockPos target = path.getTarget();
                        poiManager.getType(target).ifPresent(type -> {
                            poiManager.take(acquirablePois, (t, p) -> p.equals(target), target, 1);
                            toAcquire.set(GlobalPos.of(level.dimension(), target));
                            entityEventId.ifPresent(event -> level.broadcastEntityEvent(body, event));
                            batchCache.clear();
                            DebugPackets.sendPoiTicketCountPacket(level, target);
                        });
                    } else {
                        for (Pair<Holder<PoiType>, BlockPos> p : pois) {
                            batchCache.computeIfAbsent(p.getSecond().asLong(), k -> new JitteredLinearRetry(level.random, timestamp));
                        }
                    }
                    return true;
                }
            }));
        return acquire;
    }

    /** Copy of 1.21.1 {@code AcquirePoi.JitteredLinearRetry} (package-private there). */
    static final class JitteredLinearRetry {
        private final RandomSource random;
        private long previousAttemptTimestamp;
        private long nextScheduledAttemptTimestamp;
        private int currentDelay;

        JitteredLinearRetry(RandomSource random, long timestamp) {
            this.random = random;
            this.markAttempt(timestamp);
        }

        void markAttempt(long timestamp) {
            this.previousAttemptTimestamp = timestamp;
            int delay = this.currentDelay + this.random.nextInt(40) + 40;
            this.currentDelay = Math.min(delay, 400);
            this.nextScheduledAttemptTimestamp = timestamp + (long) this.currentDelay;
        }

        boolean isStillValid(long timestamp) {
            return timestamp - this.previousAttemptTimestamp < 400L;
        }

        boolean shouldRetry(long timestamp) {
            return timestamp >= this.nextScheduledAttemptTimestamp;
        }
    }
}
