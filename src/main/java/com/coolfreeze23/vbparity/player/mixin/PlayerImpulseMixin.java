package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-MV07 (a): landing at or above the impact height during the grace time clears the player's wind-charge / mace fall
 * protection completely, as the current game's LivingEntity.causeFallDamage does (1.21.1 kept it while the grace time
 * ran, so a second fall in the window was still measured from the old impact point).
 */
@Mixin(Player.class)
public abstract class PlayerImpulseMixin {
    @Shadow
    public Vec3 currentImpulseImpactPos;

    @Shadow
    public abstract void resetCurrentImpulseContext();

    @Inject(method = "causeFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;tryResetCurrentImpulseContext()V", ordinal = 0), cancellable = true)
    private void vbp$landedAboveImpact(float fallDistance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_PLAYER_IMPULSE_CONTEXT.get() && this.currentImpulseImpactPos.y - ((Player) (Object) this).getY() <= 0.0) {
            this.resetCurrentImpulseContext();
            cir.setReturnValue(false);
        }
    }
}
