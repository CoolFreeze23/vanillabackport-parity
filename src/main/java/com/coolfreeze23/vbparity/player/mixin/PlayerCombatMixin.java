package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.mayhem.KnownMovement;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Melee parts of the current game's Player.
 * <ul>
 *   <li>VP-DM01: the sweep speed gate is the known client movement under 2.5 x speed per tick (1.21.1: walked distance
 *   under 1 x speed, so walking never swept).</li>
 *   <li>VP-DM03: sweep targets within the fixed 3 blocks (NeoForge used the entity interaction range, 5 in creative).</li>
 *   <li>VP-DM05: hitting a projectile back resets the attack strength (the reset NeoForge moved is skipped by that return).</li>
 *   <li>VP-DM12: a player hurt by Thorns plays the normal player hurt sound (thorns.hit comes on top, see the LivingEntity part).</li>
 * </ul>
 */
@Mixin(Player.class)
public abstract class PlayerCombatMixin extends LivingEntity {
    protected PlayerCombatMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @ModifyVariable(method = "attack", at = @At(value = "STORE"), ordinal = 0)
    private double vbp$sweepSpeedGate(double walked) {
        if (!ParityConfig.NATIVE_SWEEP_ATTACK.get()) {
            return walked;
        }
        Player self = (Player) (Object) this;
        double max = this.getSpeed() * 2.5;
        return KnownMovement.of(self).horizontalDistanceSqr() < max * max ? -1.0 : Double.MAX_VALUE;
    }

    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;entityInteractionRange()D"))
    private double vbp$sweepReach(double range) {
        return ParityConfig.NATIVE_SWEEP_ATTACK.get() ? 3.0 : range;
    }

    @Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;)V", ordinal = 0))
    private void vbp$deflectResetsCooldown(CallbackInfo ci) {
        if (ParityConfig.NATIVE_DEFLECT_COOLDOWN.get()) {
            // Native onAttack: resetOnlyAttackStrengthTicker (the item-swap ticker is left alone).
            this.attackStrengthTicker = 0;
        }
    }

    @ModifyReturnValue(method = "getHurtSound", at = @At("RETURN"))
    private SoundEvent vbp$thornsHurtSound(SoundEvent original, DamageSource source) {
        return ParityConfig.NATIVE_THORNS_SOUND.get() && source.is(DamageTypes.THORNS) ? SoundEvents.PLAYER_HURT : original;
    }
}
