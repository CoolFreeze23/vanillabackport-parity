package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsideEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VBLK-X01: native LavaCauldronBlock.entityInside during a path walk: CLEAR_FREEZE, LAVA_IGNITE, then lavaHurt. */
@Mixin(LavaCauldronBlock.class)
public abstract class LavaCauldronInsideEffectsMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vbp$queue(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        InsideEffects.Collector collector = InsideEffects.current();
        if (collector == null) {
            return;
        }
        ci.cancel();
        collector.apply(InsideEffects.Type.CLEAR_FREEZE);
        collector.apply(InsideEffects.Type.LAVA_IGNITE);
        collector.runAfter(InsideEffects.Type.LAVA_IGNITE, Entity::lavaHurt);
    }
}
