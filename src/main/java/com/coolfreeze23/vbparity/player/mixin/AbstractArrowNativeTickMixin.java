package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.TridentState;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-TW08 / VP-TW09: the current game's AbstractArrow.tick ({@code stepMoveAndHit}).
 * <ul>
 *   <li>The arrow moves to each hit point in turn and applies the inside-block effects along the path it travelled
 *   (tripwire, fire, cobweb, powder snow, portals between two tick positions); a stuck arrow keeps applying them.</li>
 *   <li>All entities on the step are gathered and hit nearest-feet-first; the world border bounces arrows back
 *   (deflect REVERSE, x0.2).</li>
 *   <li>Only water and rain put an arrow out (not powder snow); water drag is applied before the move, air drag and
 *   gravity after it, and baseTick runs at the end of a flying tick (a stuck arrow runs no baseTick).</li>
 *   <li>A stuck arrow sits 0.05 back on each moving axis with zero velocity, and loses it when found inside a block.</li>
 * </ul>
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowNativeTickMixin extends Projectile {
    @Shadow
    @Nullable
    private BlockState lastState;
    @Shadow
    protected boolean inGround;
    @Shadow
    protected int inGroundTime;
    @Shadow
    public int shakeTime;
    @Shadow
    @Nullable
    private IntOpenHashSet piercingIgnoreEntityIds;

    @Unique
    @Nullable
    private Vec3 vbp$hitMovement;

    protected AbstractArrowNativeTickMixin(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract boolean isNoPhysics();

    @Shadow
    protected abstract float getWaterInertia();

    @Shadow
    protected abstract void tickDespawn();

    @Shadow
    private void startFalling() {
        throw new AssertionError();
    }

    @Shadow
    private boolean shouldFall() {
        throw new AssertionError();
    }

    @Shadow
    public abstract boolean isCritArrow();

    @Shadow
    public abstract byte getPierceLevel();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTick(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_ARROW_FLIGHT.get()) {
            return;
        }
        ci.cancel();
        boolean physicsEnabled = !this.isNoPhysics();
        Vec3 movement = this.getDeltaMovement();
        BlockPos blockPos = this.blockPosition();
        BlockState blockState = this.level().getBlockState(blockPos);
        if (!blockState.isAir() && physicsEnabled) {
            VoxelShape shape = blockState.getCollisionShape(this.level(), blockPos);
            if (!shape.isEmpty()) {
                Vec3 position = this.position();
                for (AABB aabb : shape.toAabbs()) {
                    if (aabb.move(blockPos).contains(position)) {
                        this.setDeltaMovement(Vec3.ZERO);
                        this.inGround = true;
                        break;
                    }
                }
            }
        }
        if (this.shakeTime > 0) {
            this.shakeTime--;
        }
        // Native: water and rain only. NeoForge's extinguishing fluids are kept for modded fluids.
        if (this.isInWaterOrRain() || this.isInFluidType((fluidType, height) -> this.canFluidExtinguish(fluidType))) {
            this.clearFire();
        }
        if (this.inGround && physicsEnabled) {
            // 1.21.1 un-grounds the arrow on both sides (the flag is not synced); the server half is native.
            if (this.lastState != blockState && this.shouldFall()) {
                this.startFalling();
            } else if (!this.level().isClientSide) {
                this.tickDespawn();
            }
            this.inGroundTime++;
            if (this.isAlive()) {
                ((InsidePathEntity) this).vbp$applyEffectsFromBlocks(new Vec3(this.xOld, this.yOld, this.zOld), this.position());
            }
            if (!this.level().isClientSide) {
                this.setSharedFlagOnFire(this.getRemainingFireTicks() > 0);
            }
            return;
        }
        this.inGroundTime = 0;
        Vec3 originalPosition = this.position();
        if (this.isInWater()) {
            this.setDeltaMovement(this.getDeltaMovement().scale(this.getWaterInertia()));
            Vec3 m = this.getDeltaMovement().multiply(1.0, 1.0, 1.0);
            for (int j = 0; j < 4; j++) {
                this.level().addParticle(ParticleTypes.BUBBLE, originalPosition.x - m.x * 0.25, originalPosition.y - m.y * 0.25,
                    originalPosition.z - m.z * 0.25, m.x, m.y, m.z);
            }
        }
        if (this.isCritArrow()) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(ParticleTypes.CRIT, originalPosition.x + movement.x * i / 4.0, originalPosition.y + movement.y * i / 4.0,
                    originalPosition.z + movement.z * i / 4.0, -movement.x, -movement.y + 0.2, -movement.z);
            }
        }
        float yRot = !physicsEnabled
            ? (float) (Mth.atan2(-movement.x, -movement.z) * 180.0F / (float) Math.PI)
            : (float) (Mth.atan2(movement.x, movement.z) * 180.0F / (float) Math.PI);
        float xRot = (float) (Mth.atan2(movement.y, movement.horizontalDistance()) * 180.0F / (float) Math.PI);
        this.setXRot(lerpRotation(this.getXRot(), xRot));
        this.setYRot(lerpRotation(this.getYRot(), yRot));
        if (physicsEnabled) {
            BlockHitResult blockHit = vbp$clipIncludingBorder(new ClipContext(originalPosition, originalPosition.add(movement),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            this.vbp$stepMoveAndHit(blockHit);
        } else {
            this.setPos(originalPosition.add(movement));
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocks(originalPosition, this.position());
        }
        if (!this.isInWater()) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.99F));
        }
        if (physicsEnabled && !this.inGround) {
            this.applyGravity();
        }
        super.tick();
    }

    @Unique
    private boolean vbp$borderHit;

    /** Native {@code CollisionGetter.clipIncludingBorder}. */
    @Unique
    private BlockHitResult vbp$clipIncludingBorder(ClipContext context) {
        BlockHitResult hit = this.level().clip(context);
        WorldBorder border = this.level().getWorldBorder();
        this.vbp$borderHit = false;
        if (border.isWithinBounds(context.getFrom().x, context.getFrom().z) && !border.isWithinBounds(hit.getLocation().x, hit.getLocation().z)) {
            Vec3 delta = hit.getLocation().subtract(context.getFrom());
            Direction direction = Direction.getNearest(delta.x, delta.y, delta.z);
            Vec3 clamped = new Vec3(Mth.clamp(hit.getLocation().x, border.getMinX(), border.getMaxX() - 1.0E-5F), hit.getLocation().y,
                Mth.clamp(hit.getLocation().z, border.getMinZ(), border.getMaxZ() - 1.0E-5F));
            this.vbp$borderHit = true;
            return new BlockHitResult(clamped, direction, BlockPos.containing(clamped), false);
        }
        return hit;
    }

    @Unique
    private void vbp$stepMoveAndHit(BlockHitResult blockHit) {
        boolean borderHit = this.vbp$borderHit;
        while (this.isAlive()) {
            Vec3 initialPosition = this.position();
            List<EntityHitResult> entitiesHit = new ArrayList<>(this.vbp$findHitEntities(initialPosition, blockHit.getLocation()));
            entitiesHit.sort(Comparator.comparingDouble(c -> initialPosition.distanceToSqr(c.getEntity().position())));
            EntityHitResult first = entitiesHit.isEmpty() ? null : entitiesHit.getFirst();
            Vec3 nextLocation = (first != null ? first : blockHit).getLocation();
            this.setPos(nextLocation);
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocks(initialPosition, nextLocation);
            if (entitiesHit.isEmpty()) {
                if (this.isAlive() && blockHit.getType() != HitResult.Type.MISS) {
                    if (borderHit) {
                        if (this.deflect(ProjectileDeflection.REVERSE, null, this.getOwner(), false)) {
                            this.setDeltaMovement(this.getDeltaMovement().scale(0.2));
                        }
                    } else if (!EventHooks.onProjectileImpact(this, blockHit)) {
                        this.hitTargetOrDeflectSelf(blockHit);
                    }
                    this.hasImpulse = true;
                }
                break;
            }
            if (this.isAlive() && !this.noPhysics) {
                ProjectileDeflection deflection = ProjectileDeflection.NONE;
                for (EntityHitResult hit : entitiesHit) {
                    if (EventHooks.onProjectileImpact(this, hit)) {
                        continue;
                    }
                    deflection = this.hitTargetOrDeflectSelf(hit);
                    if (!this.isAlive() || deflection != ProjectileDeflection.NONE) {
                        break;
                    }
                }
                this.hasImpulse = true;
                if (this.getPierceLevel() > 0 && deflection == ProjectileDeflection.NONE) {
                    continue;
                }
            }
            break;
        }
    }

    /** Native {@code AbstractArrow.findHitEntities} = {@code ProjectileUtil.getManyEntityHitResult} (margin from the tick count). */
    @Unique
    private List<EntityHitResult> vbp$findHitEntities(Vec3 from, Vec3 to) {
        if (this instanceof TridentState trident && trident.vbp$dealtDamage()) {
            return List.of();
        }
        float margin = Math.max(0.0F, Math.min(0.3F, (this.tickCount - 2) / 20.0F));
        AABB area = this.getBoundingBox().expandTowards(this.getDeltaMovement()).inflate(1.0);
        List<EntityHitResult> out = new ArrayList<>();
        for (Entity entity : this.level().getEntities(this, area, this::vbp$canHit)) {
            AABB box = entity.getBoundingBox();
            Optional<Vec3> exact = box.clip(from, to);
            if (exact.isPresent()) {
                out.add(new EntityHitResult(entity, exact.get()));
            } else if (margin > 0.0F) {
                Optional<Vec3> outside = box.inflate(margin).clip(from, to);
                if (outside.isPresent()) {
                    Vec3 outsidePos = outside.get();
                    Vec3 towards = box.getCenter();
                    BlockHitResult wall = vbp$clipIncludingBorder(new ClipContext(outsidePos, towards, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
                    if (wall.getType() != HitResult.Type.MISS) {
                        towards = wall.getLocation();
                    }
                    Optional<Vec3> surface = entity.getBoundingBox().clip(outsidePos, towards);
                    surface.ifPresent(p -> out.add(new EntityHitResult(entity, p)));
                }
            }
        }
        return out;
    }

    @Unique
    private boolean vbp$canHit(Entity entity) {
        if (entity instanceof Player target && this.getOwner() instanceof Player owner && !owner.canHarmPlayer(target)) {
            return false;
        }
        return this.canHitEntity(entity);
    }

    @Inject(method = "onHitBlock", at = @At("HEAD"))
    private void vbp$rememberMovement(BlockHitResult result, CallbackInfo ci) {
        this.vbp$hitMovement = this.getDeltaMovement();
    }

    /** Native onHitBlock: rest 0.05 back on each moving axis from the hit point, no leftover velocity. */
    @Inject(method = "onHitBlock", at = @At("TAIL"))
    private void vbp$nativeRestPoint(BlockHitResult result, CallbackInfo ci) {
        if (ParityConfig.NATIVE_ARROW_FLIGHT.get() && this.vbp$hitMovement != null) {
            Vec3 m = this.vbp$hitMovement;
            Vec3 offset = new Vec3(Math.signum(m.x), Math.signum(m.y), Math.signum(m.z)).scale(0.05F);
            this.setPos(result.getLocation().subtract(offset));
            this.setDeltaMovement(Vec3.ZERO);
        }
        this.vbp$hitMovement = null;
    }
}
