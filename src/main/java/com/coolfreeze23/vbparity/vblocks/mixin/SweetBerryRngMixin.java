package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-G03: native SweetBerryBushBlock.randomTick draws nextInt(5) before the light check (also in the dark).
 * The NeoForge crop-grow events still fire, once the roll and the light check pass.
 */
@Mixin(SweetBerryBushBlock.class)
public abstract class SweetBerryRngMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeOrder(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_RNG_ORDER.get()) {
            return;
        }
        ci.cancel();
        int age = state.getValue(SweetBerryBushBlock.AGE);
        if (age < 3 && random.nextInt(5) == 0 && level.getRawBrightness(pos.above(), 0) >= 9 && CommonHooks.canCropGrow(level, pos, state, true)) {
            BlockState grown = state.setValue(SweetBerryBushBlock.AGE, age + 1);
            level.setBlock(pos, grown, 2);
            CommonHooks.fireCropGrowPost(level, pos, state);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
        }
    }
}
