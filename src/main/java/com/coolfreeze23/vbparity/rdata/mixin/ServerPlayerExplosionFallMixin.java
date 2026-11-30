package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.ExplosionImpactAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.FallAfterExplosionTrigger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * DATA-A05: {@code fall_after_explosion} reads native's own explosion fields ({@code currentExplosionImpactPos},
 * {@code currentExplosionCause}): set only by an explosion hit, used and cleared by the next fall start, saved as
 * {@code last_explosion_impact_pos} and copied on respawn. 1.21.1 read the shared impulse point, which mace smashes and
 * VP-MV07's kept wind-charge protection also write, and never cleared it.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerExplosionFallMixin implements ExplosionImpactAccess {
    @Shadow
    @Nullable
    private Vec3 startingToFallPosition;

    @Unique
    @Nullable
    private Vec3 vbp$explosionImpactPos;
    @Unique
    @Nullable
    private Entity vbp$explosionCause;

    @Override
    public Vec3 vbp$explosionImpactPos() {
        return this.vbp$explosionImpactPos;
    }

    @Override
    public Entity vbp$explosionCause() {
        return this.vbp$explosionCause;
    }

    @Override
    public void vbp$setExplosion(@Nullable Vec3 pos, @Nullable Entity cause) {
        this.vbp$explosionImpactPos = pos;
        this.vbp$explosionCause = cause;
    }

    @Inject(method = "onExplosionHit", at = @At("HEAD"))
    private void vbp$explosionHit(@Nullable Entity cause, CallbackInfo ci) {
        this.vbp$explosionImpactPos = ((ServerPlayer) (Object) this).position();
        this.vbp$explosionCause = cause;
    }

    @WrapWithCondition(method = "trackStartFallingPosition", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/advancements/critereon/FallAfterExplosionTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$skipImpulseTrigger(FallAfterExplosionTrigger trigger, ServerPlayer player, Vec3 pos, @Nullable Entity cause) {
        return !ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_FALL_TRIGGER);
    }

    @Inject(method = "trackStartFallingPosition", at = @At(value = "FIELD",
        target = "Lnet/minecraft/server/level/ServerPlayer;startingToFallPosition:Lnet/minecraft/world/phys/Vec3;",
        opcode = org.objectweb.asm.Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void vbp$nativeTrigger(CallbackInfo ci) {
        if (!ParityConfig.on(ParityConfig.NATIVE_EXPLOSION_FALL_TRIGGER)) {
            return;
        }
        if (this.vbp$explosionImpactPos != null && this.startingToFallPosition != null
            && this.vbp$explosionImpactPos.y <= this.startingToFallPosition.y) {
            CriteriaTriggers.FALL_AFTER_EXPLOSION.trigger((ServerPlayer) (Object) this, this.vbp$explosionImpactPos, this.vbp$explosionCause);
        }
        this.vbp$explosionImpactPos = null;
        this.vbp$explosionCause = null;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$save(CompoundTag tag, CallbackInfo ci) {
        if (this.vbp$explosionImpactPos != null) {
            tag.put("last_explosion_impact_pos", Vec3.CODEC.encodeStart(NbtOps.INSTANCE, this.vbp$explosionImpactPos).getOrThrow());
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$load(CompoundTag tag, CallbackInfo ci) {
        this.vbp$explosionImpactPos = tag.contains("last_explosion_impact_pos")
            ? Vec3.CODEC.parse(NbtOps.INSTANCE, tag.get("last_explosion_impact_pos")).result().orElse(null)
            : null;
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void vbp$restore(ServerPlayer that, boolean keepEverything, CallbackInfo ci) {
        ExplosionImpactAccess old = (ExplosionImpactAccess) that;
        this.vbp$explosionImpactPos = old.vbp$explosionImpactPos();
        this.vbp$explosionCause = old.vbp$explosionCause();
    }
}
