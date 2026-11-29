package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraft.advancements.critereon.EntityHurtPlayerTrigger;
import net.minecraft.advancements.critereon.PlayerHurtEntityTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Damage-pipeline parts of the current game's LivingEntity.hurt.
 * <ul>
 *   <li>VP-DM11: NaN or infinite damage becomes Float.MAX_VALUE after the shield, freeze and helmet steps (1.21.1 left
 *   the entity with NaN health).</li>
 *   <li>VP-DM10: entity_hurt_player and player_hurt_entity get the damage after the shield, freeze and helmet steps
 *   (before armour) as both "dealt" and "taken".</li>
 *   <li>VP-DM12: thorns.hit plays after the hurt or death sound of every entity hurt by Thorns (PLAYERS for players,
 *   HOSTILE otherwise).</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityCombatMixin extends Entity {
    protected LivingEntityCombatMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Unique
    private static float vbp$finite(float amount) {
        return Float.isNaN(amount) || Float.isInfinite(amount) ? Float.MAX_VALUE : amount;
    }

    @ModifyVariable(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;setNewDamage(F)V", ordinal = 0), argsOnly = true)
    private float vbp$finiteLocal(float amount) {
        return ParityConfig.NATIVE_PLAYER_FIXES.get() ? vbp$finite(amount) : amount;
    }

    @ModifyArg(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/damagesource/DamageContainer;setNewDamage(F)V", ordinal = 0))
    private float vbp$finiteContainer(float amount, @Share("vbpTriggerDamage") LocalFloatRef triggerDamage) {
        float value = ParityConfig.NATIVE_PLAYER_FIXES.get() ? vbp$finite(amount) : amount;
        triggerDamage.set(value);
        return value;
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/EntityHurtPlayerTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/damagesource/DamageSource;FFZ)V"))
    private void vbp$hurtPlayerValues(EntityHurtPlayerTrigger trigger, ServerPlayer player, DamageSource source, float dealt, float taken, boolean blocked,
                                      Operation<Void> original, @Share("vbpTriggerDamage") LocalFloatRef triggerDamage) {
        if (ParityConfig.NATIVE_HURT_TRIGGER_VALUES.get()) {
            dealt = triggerDamage.get();
            taken = triggerDamage.get();
        }
        original.call(trigger, player, source, dealt, taken, blocked);
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/PlayerHurtEntityTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;FFZ)V"))
    private void vbp$hurtEntityValues(PlayerHurtEntityTrigger trigger, ServerPlayer player, Entity entity, DamageSource source, float dealt, float taken, boolean blocked,
                                      Operation<Void> original, @Share("vbpTriggerDamage") LocalFloatRef triggerDamage) {
        if (ParityConfig.NATIVE_HURT_TRIGGER_VALUES.get()) {
            dealt = triggerDamage.get();
            taken = triggerDamage.get();
        }
        original.call(trigger, player, entity, source, dealt, taken, blocked);
    }

    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;makeSound(Lnet/minecraft/sounds/SoundEvent;)V", shift = At.Shift.AFTER))
    private void vbp$thornsAfterDeathSound(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        this.vbp$secondaryHurtSound(source);
    }

    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;playHurtSound(Lnet/minecraft/world/damagesource/DamageSource;)V", shift = At.Shift.AFTER))
    private void vbp$thornsAfterHurtSound(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        this.vbp$secondaryHurtSound(source);
    }

    /** Native {@code LivingEntity.playSecondaryHurtSound}. */
    @Unique
    private void vbp$secondaryHurtSound(DamageSource source) {
        if (ParityConfig.NATIVE_THORNS_SOUND.get() && source.is(DamageTypes.THORNS)) {
            SoundSource category = (Object) this instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.THORNS_HIT, category);
        }
    }
}
