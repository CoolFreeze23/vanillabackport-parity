package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Traces N-NEW-8 / M-NEW-9 (native_rails): native PoweredRailBlock.isSameRailWithPower only relays through a rail that
 * is itself POWERED (NeoForge dropped that check).
 */
@Mixin(PoweredRailBlock.class)
public abstract class PoweredRailRelayMixin {
    @Inject(method = "isSameRailWithPower", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;hasNeighborSignal(Lnet/minecraft/core/BlockPos;)Z"), cancellable = true)
    private void vbp$onlyPoweredRails(Level level, BlockPos pos, boolean searchForward, int recursionCount, RailShape shape,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_RAILS.get() && !level.getBlockState(pos).getValue(PoweredRailBlock.POWERED)) {
            cir.setReturnValue(false);
        }
    }
}
