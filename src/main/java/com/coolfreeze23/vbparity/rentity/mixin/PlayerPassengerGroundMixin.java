package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-M05: native Player.tick sets onGround false for spectators and passengers. 1.21.1 only cleared it for
 * spectators; a riding player kept the value from before mounting (the server never updates a passenger's onGround),
 * so full-strength sword hits from a mount or boat swept.
 */
@Mixin(Player.class)
public abstract class PlayerPassengerGroundMixin {
    @Inject(method = "tick", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Player;takeXpDelay:I", opcode = Opcodes.GETFIELD, ordinal = 0))
    private void vbp$passengerNotOnGround(CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.isPassenger() && REntity.on(ParityConfig.NATIVE_PASSENGER_ON_GROUND)) {
            self.setOnGround(false);
        }
    }
}
