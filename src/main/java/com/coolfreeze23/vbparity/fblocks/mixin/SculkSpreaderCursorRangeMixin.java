package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SculkSpreader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIN-BLOCKS-04: native drops charge cursors more than 1024 blocks (chessboard) from their catalyst. */
@Mixin(SculkSpreader.class)
public abstract class SculkSpreaderCursorRangeMixin {
    @Shadow
    private List<SculkSpreader.ChargeCursor> cursors;

    @Inject(method = "updateCursors", at = @At("HEAD"))
    private void vbp$dropFarCursors(LevelAccessor level, BlockPos originPos, RandomSource random, boolean spreadVeins, CallbackInfo ci) {
        if (FBlocks.on(ParityConfig.NATIVE_BLOCK_DETAILS)) {
            FBlocks.dropUnreasonableCursors(this.cursors, originPos);
        }
    }
}
