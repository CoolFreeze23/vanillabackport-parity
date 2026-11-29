package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-TH01: the current game's ThrowableProjectile.tick. Gravity and drag come first and the move uses the new velocity
 * ({@code v' = 0.99 (v - 0.03)} instead of 1.21.1's {@code 0.99 v - 0.03}); the projectile moves to the exact hit point,
 * applies the inside-block effects along its path and runs baseTick, and only then hits, if it is still alive. A
 * throwable spawned in a bubble column gets that column's push on its first tick. Snowballs, eggs, ender pearls, potions
 * and bottles o' enchanting all use this.
 */
@Mixin(ThrowableProjectile.class)
public abstract class ThrowableProjectileTickMixin extends Projectile {
    protected ThrowableProjectileTickMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTick(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_THROWABLE_TICK.get()) {
            return;
        }
        ci.cancel();
        if (this.firstTick) {
            for (BlockPos pos : BlockPos.betweenClosed(
                net.minecraft.util.Mth.floor(this.getBoundingBox().minX), net.minecraft.util.Mth.floor(this.getBoundingBox().minY),
                net.minecraft.util.Mth.floor(this.getBoundingBox().minZ), net.minecraft.util.Mth.floor(this.getBoundingBox().maxX),
                net.minecraft.util.Mth.floor(this.getBoundingBox().maxY), net.minecraft.util.Mth.floor(this.getBoundingBox().maxZ))) {
                BlockState state = this.level().getBlockState(pos);
                if (state.is(Blocks.BUBBLE_COLUMN)) {
                    state.entityInside(this.level(), pos, this);
                }
            }
        }
        this.applyGravity();
        Vec3 movement = this.getDeltaMovement();
        Vec3 position = this.position();
        float inertia;
        if (this.isInWater()) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(ParticleTypes.BUBBLE, position.x - movement.x * 0.25, position.y - movement.y * 0.25,
                    position.z - movement.z * 0.25, movement.x, movement.y, movement.z);
            }
            inertia = 0.8F;
        } else {
            inertia = 0.99F;
        }
        this.setDeltaMovement(movement.scale(inertia));
        HitResult result = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        Vec3 from = this.position();
        Vec3 newPosition = result.getType() != HitResult.Type.MISS ? result.getLocation() : from.add(this.getDeltaMovement());
        this.setPos(newPosition);
        this.updateRotation();
        ((InsidePathEntity) this).vbp$applyEffectsFromBlocks(new Vec3(this.xOld, this.yOld, this.zOld), this.position());
        super.tick();
        if (result.getType() != HitResult.Type.MISS && this.isAlive() && !EventHooks.onProjectileImpact(this, result)) {
            this.hitTargetOrDeflectSelf(result);
        }
    }
}
