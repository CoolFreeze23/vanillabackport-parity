package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlimeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Trace S-NEW-4: native SlimeBlock.fallOn only applies the zero-multiplier fall damage when the entity does not
 * suppress the bounce; a sneaking entity gets nothing (1.21.1: the full Block.fallOn damage).
 */
@Mixin(SlimeBlock.class)
public abstract class SlimeSneakMixin {
    @Inject(method = "fallOn", at = @At("HEAD"), cancellable = true)
    private void vbp$noSneakDamage(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance, CallbackInfo ci) {
        if (entity.isSuppressingBounce() && ParityConfig.nativeSlimeSneak()) {
            ci.cancel();
        }
    }
}
