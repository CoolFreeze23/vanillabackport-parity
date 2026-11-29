package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Trace A-NEW-13: native BambooStalkBlock.randomTick draws nextInt(3) first, then checks space, light and height. */
@Mixin(BambooStalkBlock.class)
public abstract class BambooRngMixin {
    @Shadow
    protected abstract int getHeightBelowUpToMax(BlockGetter level, BlockPos pos);

    @Shadow
    protected abstract void growBamboo(BlockState state, Level level, BlockPos pos, RandomSource random, int age);

    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOrder(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_RNG_ORDER.get()) {
            return;
        }
        ci.cancel();
        if (state.getValue(BambooStalkBlock.STAGE) == 0
            && random.nextInt(3) == 0 && level.isEmptyBlock(pos.above()) && level.getRawBrightness(pos.above(), 0) >= 9) {
            int height = this.getHeightBelowUpToMax(level, pos) + 1;
            if (height < 16 && CommonHooks.canCropGrow(level, pos, state, true)) {
                this.growBamboo(state, level, pos, random, height);
                CommonHooks.fireCropGrowPost(level, pos, state);
            }
        }
    }
}
