package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native ProjectileUtil.getHitResultOnMoveVector (thrown and hurting projectiles, llama spit, shulker bullets, fishing
 * hooks, firework rockets):
 * <ul>
 * <li>RES-ENT-P05: the entity hit is the point where the path enters the target's box inflated by computeMargin
 * (0 on the first two ticks, then +0.05 a tick up to 0.3), not the target's feet with a fixed 0.3 margin.</li>
 * <li>RES-ENT-P06: the block clip includes the world border (CollisionGetter.clipIncludingBorder).</li>
 * </ul>
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilNativeMixin {
    @Inject(method = "getHitResultOnMoveVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;)Lnet/minecraft/world/phys/HitResult;",
        at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeMoveVector(Entity source, Predicate<Entity> matching, CallbackInfoReturnable<HitResult> cir) {
        if (REntity.on(ParityConfig.NATIVE_PROJECTILE_HIT_TEST)) {
            cir.setReturnValue(vbp$hitResult(source, matching, ClipContext.Block.COLLIDER));
        }
    }

    @Inject(method = "getHitResultOnMoveVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;Lnet/minecraft/world/level/ClipContext$Block;)Lnet/minecraft/world/phys/HitResult;",
        at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeMoveVectorClip(Entity source, Predicate<Entity> matching, ClipContext.Block clipType, CallbackInfoReturnable<HitResult> cir) {
        if (REntity.on(ParityConfig.NATIVE_PROJECTILE_HIT_TEST)) {
            cir.setReturnValue(vbp$hitResult(source, matching, clipType));
        }
    }

    /** Native ProjectileUtil.computeMargin. */
    @Unique
    private static float vbp$computeMargin(Entity source) {
        return Math.max(0.0F, Math.min(0.3F, (source.tickCount - 2) / 20.0F));
    }

    /** Native getHitResult(from, source, matching, delta, level, computeMargin(source), clipType). */
    @Unique
    private static HitResult vbp$hitResult(Entity source, Predicate<Entity> matching, ClipContext.Block clipType) {
        Vec3 delta = source.getDeltaMovement();
        Level level = source.level();
        Vec3 from = source.position();
        Vec3 to = from.add(delta);
        ClipContext ctx = new ClipContext(from, to, clipType, ClipContext.Fluid.NONE, source);
        HitResult hitResult = ParityConfig.on(ParityConfig.NATIVE_PROJECTILE_BORDER_HIT)
            ? com.coolfreeze23.vbparity.engine.BorderClip.clipIncludingBorder(level, ctx)
            : level.clip(ctx);
        if (hitResult.getType() != HitResult.Type.MISS) {
            to = hitResult.getLocation();
        }
        float margin = vbp$computeMargin(source);
        double nearest = Double.MAX_VALUE;
        Optional<Vec3> nearestLocation = Optional.empty();
        Entity hitEntity = null;
        for (Entity entity : level.getEntities(source, source.getBoundingBox().expandTowards(delta).inflate(1.0), matching)) {
            AABB box = entity.getBoundingBox().inflate(margin);
            Optional<Vec3> location = box.clip(from, to);
            if (location.isPresent()) {
                double distance = from.distanceToSqr(location.get());
                if (distance < nearest) {
                    hitEntity = entity;
                    nearest = distance;
                    nearestLocation = location;
                }
            }
        }
        return hitEntity == null ? hitResult : new EntityHitResult(hitEntity, nearestLocation.get());
    }

    /** Native CollisionGetter.clipIncludingBorder. */
    @Unique
    private static BlockHitResult vbp$clipIncludingBorder(Level level, ClipContext context) {
        BlockHitResult hitResult = level.clip(context);
        WorldBorder border = level.getWorldBorder();
        if (border.isWithinBounds(context.getFrom()) && !border.isWithinBounds(hitResult.getLocation())) {
            Vec3 delta = hitResult.getLocation().subtract(context.getFrom());
            Direction direction = Direction.getNearest(delta.x, delta.y, delta.z);
            Vec3 location = hitResult.getLocation();
            Vec3 hit = new Vec3(Mth.clamp(location.x, border.getMinX(), border.getMaxX() - 1.0E-5F), location.y,
                Mth.clamp(location.z, border.getMinZ(), border.getMaxZ() - 1.0E-5F));
            return new BlockHitResult(hit, direction, BlockPos.containing(hit), false);
        }
        return hitResult;
    }
}
