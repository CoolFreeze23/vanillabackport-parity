package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-FA-04: native flower search: a +-5 Manhattan walk over {@code #bee_attractive}, only flowers the bee can path to,
 * unreachable ones remembered for 600 ticks. The 20-tick flower check moved to the ValidateFlowerGoal.
 * With the switch off, GARDEN-16's predicate wrap on the 1.21.1 search still applies.
 */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeePollinateGoal")
public abstract class BeePollinateGoalNativeMixin {
    @Shadow
    @Final
    Bee this$0;

    @Unique
    private Long2LongOpenHashMap vbp$unreachableFlowerCache = new Long2LongOpenHashMap();

    @Inject(method = "findNearbyFlower", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSearch(CallbackInfoReturnable<Optional<BlockPos>> cir) {
        if (!BeeForaging.on()) {
            return;
        }
        Bee bee = this.this$0;
        long gameTime = bee.level().getGameTime();
        Long2LongOpenHashMap tempCache = new Long2LongOpenHashMap();
        for (BlockPos pos : BlockPos.withinManhattan(bee.blockPosition(), 5, 5, 5)) {
            long unreachableUntil = this.vbp$unreachableFlowerCache.getOrDefault(pos.asLong(), Long.MIN_VALUE);
            if (gameTime < unreachableUntil) {
                tempCache.put(pos.asLong(), unreachableUntil);
            } else if (BeeForaging.attractsBees(bee.level().getBlockState(pos))) {
                Path path = bee.getNavigation().createPath(pos, 1);
                if (path != null && path.canReach()) {
                    cir.setReturnValue(Optional.of(pos.immutable()));
                    return;
                }
                tempCache.put(pos.asLong(), gameTime + 600L);
            }
        }
        this.vbp$unreachableFlowerCache = tempCache;
        cir.setReturnValue(Optional.empty());
    }

    @WrapOperation(method = "canBeeContinueToUse", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Bee;isFlowerValid(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$noFlowerCheck(Bee bee, BlockPos pos, Operation<Boolean> original) {
        return BeeForaging.on() || original.call(bee, pos);
    }
}
