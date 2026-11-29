package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PlayerTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Movement parts of the current game's LivingEntity.
 * <ul>
 *   <li>VP-MV01: fall damage {@code floor((fd + 1e-6 - safe) * modifier * multiplier)} (1.21.1 {@code ceil}); landing
 *   particles start at fall power 1 and use the same power.</li>
 *   <li>VP-MV04: a jump keeps a higher upward speed than the jump power.</li>
 *   <li>VP-MV05: gliding into a climbable block outside {@code #can_glide_through} stops the glide (air movement for
 *   that tick); while gliding, {@code #can_glide_through} blocks (vines) are not climbable; the fall-distance cap runs at
 *   the start of every gliding tick.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMovementMixin extends Entity {
    protected LivingEntityMovementMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract boolean isFallFlying();

    @Shadow
    public abstract boolean onClimbable();

    @Shadow
    public abstract double getAttributeValue(Holder<Attribute> attribute);

    @Inject(method = "calculateFallDamage", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeFallDamage(float fallDistance, float damageMultiplier, CallbackInfoReturnable<Integer> cir) {
        if (!ParityConfig.NATIVE_FALL_DAMAGE.get()) {
            return;
        }
        if (this.getType().is(EntityTypeTags.FALL_DAMAGE_IMMUNE)) {
            cir.setReturnValue(0);
            return;
        }
        double power = (double) fallDistance + 1.0E-6 - this.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
        cir.setReturnValue(Mth.floor(power * damageMultiplier * this.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER)));
    }

    /** {@code fd > safe'} with safe' the next double below {@code safe + 1 - 1e-6} is native's {@code floor(fd + 1e-6 - safe) >= 1}. */
    @ModifyExpressionValue(method = "checkFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getAttributeValue(Lnet/minecraft/core/Holder;)D", ordinal = 0))
    private double vbp$particleThreshold(double safe) {
        return ParityConfig.NATIVE_FALL_DAMAGE.get() ? Math.nextDown(safe + 1.0 - 1.0E-6) : safe;
    }

    @ModifyExpressionValue(method = "checkFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;ceil(D)I"))
    private int vbp$particlePower(int power) {
        if (!ParityConfig.NATIVE_FALL_DAMAGE.get()) {
            return power;
        }
        return Math.max(0, Mth.floor((double) this.fallDistance + 1.0E-6 - this.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)));
    }

    @WrapOperation(method = "jumpFromGround", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V", ordinal = 0))
    private void vbp$jumpKeepsVelocity(LivingEntity self, double x, double y, double z, Operation<Void> original) {
        if (ParityConfig.NATIVE_JUMP_VELOCITY.get()) {
            y = Math.max(y, self.getDeltaMovement().y);
        }
        original.call(self, x, y, z);
    }

    @Inject(method = "onClimbable", at = @At("HEAD"), cancellable = true)
    private void vbp$glideThrough(CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_GLIDE_CLIMBABLE.get() && !this.isSpectator() && this.isFallFlying() && this.getInBlockState().is(PlayerTags.CAN_GLIDE_THROUGH)) {
            cir.setReturnValue(false);
        }
    }

    @WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isFallFlying()Z"))
    private boolean vbp$stopGlideOnClimbable(LivingEntity self, Operation<Boolean> original) {
        boolean gliding = original.call(self);
        if (gliding && ParityConfig.NATIVE_GLIDE_CLIMBABLE.get() && this.onClimbable()) {
            this.setSharedFlag(7, true);
            this.setSharedFlag(7, false);
            return false;
        }
        return gliding;
    }

    @Inject(method = "updateFallFlying", at = @At("HEAD"))
    private void vbp$glideFallCap(CallbackInfo ci) {
        if (ParityConfig.NATIVE_GLIDE_CLIMBABLE.get() && this.getSharedFlag(7)) {
            this.checkSlowFallDistance();
        }
    }
}
