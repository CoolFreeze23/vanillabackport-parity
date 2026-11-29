package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VP-MV16: the current game picks SLEEPING, then SWIMMING, then FALL_FLYING (1.21.1 put gliding first). */
@Mixin(Player.class)
public abstract class PlayerPoseMixin {
    @ModifyExpressionValue(method = "updatePlayerPose", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isFallFlying()Z", ordinal = 0))
    private boolean vbp$swimBeforeGlide(boolean gliding) {
        Player self = (Player) (Object) this;
        return gliding && !(ParityConfig.NATIVE_POSE_PRIORITY.get() && (self.isSleeping() || self.isSwimming()));
    }
}
