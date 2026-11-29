package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Traces A-NEW-3 / S-NEW-6: native BannerBlock, CeilingHangingSignBlock and StandingSignBlock register their default
 * state with ROTATION 8 (1.21.1: 0), so /setblock, /fill and code using defaultBlockState() face north. Read at use
 * time through Block.defaultBlockState (the stored default stays 0, so saves and other mods are unaffected).
 */
@Mixin(Block.class)
public abstract class DefaultRotationMixin {
    @Inject(method = "defaultBlockState", at = @At("RETURN"), cancellable = true)
    private void vbp$rotation8(CallbackInfoReturnable<BlockState> cir) {
        Object self = this;
        if ((self instanceof BannerBlock || self instanceof StandingSignBlock || self instanceof CeilingHangingSignBlock)
            && VBlocks.on(ParityConfig.NATIVE_DEFAULT_ROTATION)) {
            BlockState state = cir.getReturnValue();
            if (state != null && state.hasProperty(BlockStateProperties.ROTATION_16) && state.getValue(BlockStateProperties.ROTATION_16) == 0) {
                cir.setReturnValue(state.setValue(BlockStateProperties.ROTATION_16, 8));
            }
        }
    }
}
