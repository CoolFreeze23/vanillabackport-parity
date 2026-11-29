package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Trace S-NEW-3 (native_place_order): while snapshots are captured, Level.setBlock still notifies at once (see PlaceOrderChunkMixin). */
@Mixin(Level.class)
public abstract class PlaceOrderLevelMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
        ordinal = 1, shift = At.Shift.AFTER))
    private void vbp$notifyNow(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir,
                               @Local LevelChunk chunk, @Local BlockSnapshot snapshot, @Local(ordinal = 2) BlockState previous) {
        if (snapshot != null && ParityConfig.NATIVE_PLACE_ORDER.get()) {
            ((Level) (Object) this).markAndNotifyBlock(pos, chunk, previous, state, flags, recursionLeft);
        }
    }
}
