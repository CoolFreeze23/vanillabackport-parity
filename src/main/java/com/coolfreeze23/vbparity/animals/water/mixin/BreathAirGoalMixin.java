package com.coolfreeze23.vbparity.animals.water.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.animals.water.NeighborColumn;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.BreathAirGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-GW-08: native BreathAirGoal stops the current path when it starts, and searches {@code BlockPos.neighborColumn}:
 * the mob's own column bottom-up, then the north, east, south and west columns (no diagonals), up to 8 blocks.
 */
@Mixin(BreathAirGoal.class)
public abstract class BreathAirGoalMixin {
    @Shadow
    @Final
    private PathfinderMob mob;

    @Inject(method = "start", at = @At("HEAD"))
    private void vbp$stopPath(CallbackInfo ci) {
        if (ParityConfig.NATIVE_DOLPHIN_AI.get()) {
            this.mob.getNavigation().stop();
        }
    }

    @Redirect(method = "findAirPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;betweenClosed(IIIIII)Ljava/lang/Iterable;"))
    private Iterable<BlockPos> vbp$neighborColumn(int x1, int y1, int z1, int x2, int y2, int z2) {
        if (!ParityConfig.NATIVE_DOLPHIN_AI.get()) {
            return BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2);
        }
        return new NeighborColumn(this.mob.getBlockX(), this.mob.getBlockY(), this.mob.getBlockZ(), this.mob.getBlockY() + 8);
    }
}
