package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.NativeXp;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.XpOrbTargetingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The current game's experience orb.
 * <ul>
 *   <li>VP-HX04 (native_xp_orb_follow): the orb looks for the nearest player (within 8, not a spectator, alive) every
 *   tick whenever it has none or its player left the range, and is pulled with no 8-block guard; merging still scans
 *   every 20 ticks.</li>
 *   <li>VP-HX05 (native_xp_orb_physics): no gravity while inside collision; pushed out only when not following a player
 *   and the next step is also blocked; ground friction on all three axes; it bounces only on a real landing, at 40 % of
 *   the impact speed (1.21.1 hopped every tick on the ground).</li>
 *   <li>VP-HX06 (native_xp_orb_physics): spawn yaw from nextFloat, double-precision spread, the optional rough direction
 *   (the spread is flipped away from it and the orb starts half its size along it), and an orb created inside collision
 *   is moved to the nearest free spot at once.</li>
 *   <li>VP-HX12: an orb loaded without "Health" has 5 health (native_player_fixes).</li>
 * </ul>
 */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbNativeMixin extends Entity {
    @Shadow
    private int age;
    @Shadow
    private int health;
    @Shadow
    private Player followingPlayer;

    protected ExperienceOrbNativeMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    protected abstract void setUnderwaterMovement();

    @Shadow
    private void scanForEntities() {
        throw new AssertionError();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDI)V", at = @At("TAIL"))
    private void vbp$nativeSpawn(Level level, double x, double y, double z, int value, CallbackInfo ci) {
        Vec3 roughly = NativeXp.takeRoughDirection();
        if (level.isClientSide || !ParityConfig.NATIVE_XP_ORB_PHYSICS.get()) {
            return;
        }
        Vec3 pos = this.position();
        this.setYRot(this.random.nextFloat() * 360.0F);
        Vec3 spread = new Vec3((this.random.nextDouble() * 0.2 - 0.1) * 2.0, this.random.nextDouble() * 0.2 * 2.0, (this.random.nextDouble() * 0.2 - 0.1) * 2.0);
        if (roughly.lengthSqr() > 0.0 && roughly.dot(spread) < 0.0) {
            spread = spread.scale(-1.0);
        }
        double size = this.getBoundingBox().getSize();
        this.setPos(pos.add(roughly.normalize().scale(size * 0.5)));
        this.setDeltaMovement(spread);
        if (!level.noCollision(this.getBoundingBox())) {
            Vec3 center = this.position().add(0.0, this.getBbHeight() / 2.0, 0.0);
            VoxelShape allowed = Shapes.create(AABB.ofSize(center, size, size, size));
            level.findFreePosition(this, allowed, center, this.getBbWidth(), this.getBbHeight(), this.getBbWidth())
                .ifPresent(p -> this.setPos(p.add(0.0, -this.getBbHeight() / 2.0, 0.0)));
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTick(CallbackInfo ci) {
        boolean follow = ParityConfig.NATIVE_XP_ORB_FOLLOW.get();
        boolean physics = ParityConfig.NATIVE_XP_ORB_PHYSICS.get();
        if (!follow && !physics) {
            return;
        }
        ci.cancel();
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        boolean colliding = !this.level().noCollision(this.getBoundingBox());
        if (this.isEyeInFluid(FluidTags.WATER)) {
            this.setUnderwaterMovement();
        } else if (!physics || !colliding) {
            this.applyGravity();
        }
        if (this.level().getFluidState(this.blockPosition()).is(FluidTags.LAVA)) {
            this.setDeltaMovement((this.random.nextFloat() - this.random.nextFloat()) * 0.2F, 0.2F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F);
        }
        if (!physics && colliding) {
            this.moveTowardsClosestSpace(this.getX(), (this.getBoundingBox().minY + this.getBoundingBox().maxY) / 2.0, this.getZ());
        }
        if (follow) {
            if (this.tickCount % 20 == 1) {
                Player kept = this.followingPlayer;
                this.scanForEntities();
                this.followingPlayer = kept;
            }
            this.vbp$followNearbyPlayer();
        } else {
            if (this.tickCount % 20 == 1) {
                this.scanForEntities();
            }
            if (this.followingPlayer != null && (this.followingPlayer.isSpectator() || this.followingPlayer.isDeadOrDying())) {
                this.followingPlayer = null;
            }
            if (this.followingPlayer != null) {
                Vec3 delta = this.vbp$towardsPlayer();
                double d0 = delta.lengthSqr();
                if (d0 < 64.0) {
                    double power = 1.0 - Math.sqrt(d0) / 8.0;
                    this.setDeltaMovement(this.getDeltaMovement().add(delta.normalize().scale(power * power * 0.1)));
                }
            }
        }
        if (physics && this.followingPlayer == null && !this.level().isClientSide && colliding
            && !this.level().noCollision(this.getBoundingBox().move(this.getDeltaMovement()))) {
            this.moveTowardsClosestSpace(this.getX(), (this.getBoundingBox().minY + this.getBoundingBox().maxY) / 2.0, this.getZ());
            this.hasImpulse = true;
        }
        double fallSpeed = this.getDeltaMovement().y;
        this.move(MoverType.SELF, this.getDeltaMovement());
        // RES-ENT-P01: native applyEffectsFromBlocks right after the move (lava, fire, portals, bubble columns, cobwebs)
        if (com.coolfreeze23.vbparity.vblocks.InsidePathEntity.on()) {
            ((com.coolfreeze23.vbparity.vblocks.InsidePathEntity) this).vbp$applyEffectsFromBlocks();
        }
        float friction = 0.98F;
        if (this.onGround()) {
            BlockPos below = this.getBlockPosBelowThatAffectsMyMovement();
            friction = this.level().getBlockState(below).getFriction(this.level(), below, this) * 0.98F;
        }
        if (physics) {
            this.setDeltaMovement(this.getDeltaMovement().scale(friction));
            if (this.verticalCollisionBelow && fallSpeed < -this.getGravity()) {
                this.setDeltaMovement(new Vec3(this.getDeltaMovement().x, -fallSpeed * 0.4, this.getDeltaMovement().z));
            }
        } else {
            this.setDeltaMovement(this.getDeltaMovement().multiply(friction, 0.98, friction));
            if (this.onGround()) {
                this.setDeltaMovement(this.getDeltaMovement().multiply(1.0, -0.9, 1.0));
            }
        }
        this.age++;
        if (this.age >= 6000) {
            this.discard();
        }
    }

    @Unique
    private Vec3 vbp$towardsPlayer() {
        return new Vec3(this.followingPlayer.getX() - this.getX(),
            this.followingPlayer.getY() + this.followingPlayer.getEyeHeight() / 2.0 - this.getY(),
            this.followingPlayer.getZ() - this.getZ());
    }

    /** Native {@code ExperienceOrb.followNearbyPlayer}; the NeoForge targeting event still picks the candidate. */
    @Unique
    private void vbp$followNearbyPlayer() {
        if (this.followingPlayer == null || this.followingPlayer.isSpectator() || this.followingPlayer.distanceToSqr(this) > 64.0) {
            Player nearest = NeoForge.EVENT_BUS.post(new XpOrbTargetingEvent((ExperienceOrb) (Object) this, 8.0)).getFollowingPlayer();
            this.followingPlayer = nearest != null && !nearest.isSpectator() && !nearest.isDeadOrDying() ? nearest : null;
        }
        if (this.followingPlayer != null) {
            Vec3 delta = this.vbp$towardsPlayer();
            double power = 1.0 - Math.sqrt(delta.lengthSqr()) / 8.0;
            this.setDeltaMovement(this.getDeltaMovement().add(delta.normalize().scale(power * power * 0.1)));
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$defaultHealth(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("Health", 99) && ParityConfig.NATIVE_PLAYER_FIXES.get()) {
            this.health = 5;
        }
    }
}
