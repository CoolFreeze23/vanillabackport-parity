package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-B10: when the current game places an active exit portal it breaks, with drops, every block that isn't already
 * the end stone below, the air above or the portal itself ({@code EndPodiumFeature.dropPreviousAndSetBlock}).
 * 1.21.1 replaces them silently. Inactive podiums (world generation, respawn) are unchanged.
 */
@Mixin(EndPodiumFeature.class)
public abstract class EndPodiumDropsMixin {
    @Shadow
    @Final
    private boolean active;

    @Unique
    private void vbp$dropPreviousAndSet(LevelWriter writer, BlockPos pos, BlockState state, Operation<Void> original) {
        if (this.active && writer instanceof WorldGenLevel level && ParityConfig.NATIVE_EXIT_PORTAL_DROPS.get()) {
            if (!level.getBlockState(pos).is(state.getBlock())) {
                level.destroyBlock(pos, true, null);
                original.call((EndPodiumFeature) (Object) this, writer, pos, state);
            }
            return;
        }
        original.call((EndPodiumFeature) (Object) this, writer, pos, state);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;setBlock(Lnet/minecraft/world/level/LevelWriter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void vbp$endStone(EndPodiumFeature feature, LevelWriter writer, BlockPos pos, BlockState state, Operation<Void> original) {
        this.vbp$dropPreviousAndSet(writer, pos, state, original);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE", ordinal = 2,
        target = "Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;setBlock(Lnet/minecraft/world/level/LevelWriter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void vbp$air(EndPodiumFeature feature, LevelWriter writer, BlockPos pos, BlockState state, Operation<Void> original) {
        this.vbp$dropPreviousAndSet(writer, pos, state, original);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE", ordinal = 4,
        target = "Lnet/minecraft/world/level/levelgen/feature/EndPodiumFeature;setBlock(Lnet/minecraft/world/level/LevelWriter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
    private void vbp$portal(EndPodiumFeature feature, LevelWriter writer, BlockPos pos, BlockState state, Operation<Void> original) {
        this.vbp$dropPreviousAndSet(writer, pos, state, original);
    }
}
