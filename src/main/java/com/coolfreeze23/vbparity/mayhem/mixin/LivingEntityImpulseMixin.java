package com.coolfreeze23.vbparity.mayhem.mixin;

import com.coolfreeze23.vbparity.mayhem.ImpulseContext;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TPHYS-CE02: native LivingEntity impulse context for every non-player living entity (players keep 1.21.1's Player fields,
 * which behave the same): the grace time counts down at the end of tick, is saved as current_impulse_context_reset_grace_time
 * and current_explosion_impact_pos like natively, and causeFallDamage measures the fall from the impact position while a
 * context is set (reset on landing above it, or after the grace time, or when fall damage is taken).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityImpulseMixin extends Entity implements ImpulseContext {
    @Unique
    private int vbparity$graceTime;
    @Unique
    @Nullable
    private Vec3 vbparity$impactPos;

    protected LivingEntityImpulseMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public void vbparity$applyPostImpulseGraceTime(int ticks) {
        this.vbparity$graceTime = Math.max(this.vbparity$graceTime, ticks);
    }

    @Override
    public int vbparity$impulseGraceTime() {
        return this.vbparity$graceTime;
    }

    @Override
    @Nullable
    public Vec3 vbparity$impulseImpactPos() {
        return this.vbparity$impactPos;
    }

    @Override
    public void vbparity$setIgnoreFallDamageFromCurrentImpulse(Vec3 impactPos) {
        this.vbparity$applyPostImpulseGraceTime(40);
        this.vbparity$impactPos = impactPos;
    }

    @Unique
    private boolean vbparity$nativeContext() {
        return !((Object) this instanceof Player) && ParityConfig.NATIVE_LUNGE_GRACE.get();
    }

    @Unique
    private void vbparity$resetImpulseContext() {
        this.vbparity$graceTime = 0;
        this.vbparity$impactPos = null;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void vbparity$tickGraceTime(CallbackInfo ci) {
        if (!((Object) this instanceof Player) && this.vbparity$graceTime > 0) {
            this.vbparity$graceTime--;
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbparity$saveImpulseContext(CompoundTag tag, CallbackInfo ci) {
        if (this.vbparity$nativeContext()) {
            tag.putInt("current_impulse_context_reset_grace_time", this.vbparity$graceTime);
            if (this.vbparity$impactPos != null) {
                tag.put("current_explosion_impact_pos", Vec3.CODEC.encodeStart(NbtOps.INSTANCE, this.vbparity$impactPos).getOrThrow());
            }
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbparity$loadImpulseContext(CompoundTag tag, CallbackInfo ci) {
        if (!((Object) this instanceof Player)) {
            this.vbparity$graceTime = tag.getInt("current_impulse_context_reset_grace_time");
            this.vbparity$impactPos = tag.contains("current_explosion_impact_pos")
                ? Vec3.CODEC.parse(NbtOps.INSTANCE, tag.get("current_explosion_impact_pos")).result().orElse(null)
                : null;
        }
    }

    /** Native: effectiveFallDistance = min(fallDistance, impactY - y) while ignoring fall damage from the current impulse. */
    @ModifyVariable(
        method = "causeFallDamage",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;causeFallDamage(FFLnet/minecraft/world/damagesource/DamageSource;)Z"),
        argsOnly = true,
        ordinal = 0
    )
    private float vbparity$impulseFallDistance(float fallDistance) {
        if (!this.vbparity$nativeContext() || this.vbparity$impactPos == null) {
            return fallDistance;
        }
        double effective = Math.min(fallDistance, this.vbparity$impactPos.y - this.getY());
        if (effective <= 0.0) {
            this.vbparity$resetImpulseContext();
        } else if (this.vbparity$graceTime == 0) {
            this.vbparity$resetImpulseContext();
        }
        return (float) effective;
    }

    @ModifyExpressionValue(
        method = "causeFallDamage",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;calculateFallDamage(FF)I")
    )
    private int vbparity$resetOnFallDamage(int damage) {
        if (damage > 0 && this.vbparity$nativeContext()) {
            this.vbparity$resetImpulseContext();
        }
        return damage;
    }
}
