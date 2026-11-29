package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.Frogspawn;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FrogspawnBlock;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-GW-14: frogspawn stays on what the native supports_frogspawn tags allow, with nothing but air above. */
@Mixin(FrogspawnBlock.class)
public abstract class FrogspawnTagMixin {
    @Inject(method = "mayPlaceOn", at = @At("HEAD"), cancellable = true)
    private static void vbp$tags(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_MOB_DATA.get()) {
            cir.setReturnValue(Frogspawn.supports(level, pos) && level.getFluidState(pos.above()).is(Fluids.EMPTY));
        }
    }
}
