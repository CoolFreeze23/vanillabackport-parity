package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Minecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trace M-NEW-8: native Minecart.interact mounts on the server inside its condition, then calls startRiding again,
 * which fails (already riding), so the server result is PASS and player_interacted_with_entity does not fire.
 */
@Mixin(Minecart.class)
public abstract class MinecartMountMixin {
    @Inject(method = "interact", at = @At("RETURN"), cancellable = true)
    private void vbp$nativePass(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        Minecart self = (Minecart) (Object) this;
        if (ParityConfig.NATIVE_BLOCK_DETAILS.get() && !self.level().isClientSide && cir.getReturnValue() == InteractionResult.CONSUME
            && player.getVehicle() == self) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
