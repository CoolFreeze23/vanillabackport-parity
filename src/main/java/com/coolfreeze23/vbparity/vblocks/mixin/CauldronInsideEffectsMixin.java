package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsideEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-X01: native LayeredCauldronBlock.entityInside during a path walk (the walk already tested the native contents
 * shape): a burning entity lowers the level before EXTINGUISH, then EXTINGUISH.
 */
@Mixin(LayeredCauldronBlock.class)
public abstract class CauldronInsideEffectsMixin {
    @Shadow
    private void handleEntityOnFireInside(BlockState state, Level level, BlockPos pos) {
        throw new AssertionError();
    }

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vbp$queue(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        InsideEffects.Collector collector = InsideEffects.current();
        if (collector == null) {
            return;
        }
        ci.cancel();
        if (level instanceof ServerLevel server) {
            BlockPos position = pos.immutable();
            collector.runBefore(InsideEffects.Type.EXTINGUISH, e -> {
                if (e.isOnFire() && e.mayInteract(server, position)) {
                    this.handleEntityOnFireInside(state, level, position);
                }
            });
        }
        collector.apply(InsideEffects.Type.EXTINGUISH);
    }
}
