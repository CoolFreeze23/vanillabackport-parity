package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-I06: the current game's shulker bullet looks its target up in its own level every tick (a target that changed
 * dimension or unloaded is dropped and the bullet falls), moves, applies block effects, and only then hits, if it is
 * still alive. 1.21.1 hits from the start of the tick and keeps homing on a player in another dimension.
 */
@Mixin(ShulkerBullet.class)
public abstract class ShulkerBulletTickMixin extends Projectile {
    @Shadow
    @Nullable
    private Entity finalTarget;
    @Shadow
    @Nullable
    private UUID targetId;

    protected ShulkerBulletTickMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Unique
    @Nullable
    private HitResult vbp$pendingHit;

    @Inject(method = "tick", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/world/entity/projectile/Projectile;tick()V"))
    private void vbp$resolveTarget(CallbackInfo ci) {
        this.vbp$pendingHit = null;
        ShulkerBullet self = (ShulkerBullet) (Object) this;
        if (!ParityConfig.NATIVE_SHULKER_BULLET_TICK.get() || !(self.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = this.finalTarget != null ? this.finalTarget.getUUID() : this.targetId;
        Entity target = id == null ? null : level.getEntity(id);
        if (target == null) {
            this.finalTarget = null;
            this.targetId = null;
        } else {
            this.finalTarget = target;
            this.targetId = id;
        }
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/ShulkerBullet;hitTargetOrDeflectSelf(Lnet/minecraft/world/phys/HitResult;)Lnet/minecraft/world/entity/projectile/ProjectileDeflection;"))
    private boolean vbp$hitAfterMove(ShulkerBullet bullet, HitResult hit) {
        if (ParityConfig.NATIVE_SHULKER_BULLET_TICK.get()) {
            this.vbp$pendingHit = hit;
            return false;
        }
        return true;
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/projectile/ShulkerBullet;checkInsideBlocks()V"))
    private boolean vbp$blocksAfterMove(ShulkerBullet bullet) {
        return !ParityConfig.NATIVE_SHULKER_BULLET_TICK.get();
    }

    @Inject(method = "tick", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/world/entity/projectile/ShulkerBullet;setPos(DDD)V"))
    private void vbp$moveThenHit(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_SHULKER_BULLET_TICK.get()) {
            return;
        }
        this.checkInsideBlocks();
        HitResult hit = this.vbp$pendingHit;
        this.vbp$pendingHit = null;
        ShulkerBullet self = (ShulkerBullet) (Object) this;
        if (hit != null && self.isAlive()) {
            this.hitTargetOrDeflectSelf(hit);
        }
    }
}
