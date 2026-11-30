package com.coolfreeze23.vbparity.rentity.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.AbstractNautilus;
import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native PathNavigation:
 * <ul>
 * <li>RES-ENT-N03: recomputePath is delayed (hasDelayedRecomputation) while the mob cannot update its path, instead of
 * replacing the path with createPath's null.</li>
 * <li>RES-ENT-N09 (+ AI-MNT-D5 for every water-bound mob): followThePath measures the distance to node + 0.5 (not
 * NeoForge's MC-94054 centred footprint), strictly below maxDistanceToWaypoint, and below
 * getMaxVerticalDistanceToWaypoint (0.5 for water-bound navigation, else 1.0).</li>
 * </ul>
 */
@Mixin(PathNavigation.class)
public abstract class PathNavigationNativeMixin {
    @Shadow
    @Final
    protected Mob mob;
    @Shadow
    @Nullable
    protected Path path;
    @Shadow
    protected float maxDistanceToWaypoint;
    @Shadow
    protected boolean hasDelayedRecomputation;

    @Shadow
    protected abstract boolean canUpdatePath();

    @Shadow
    protected abstract Vec3 getTempMobPos();

    @Shadow
    public abstract boolean canCutCorner(PathType pathType);

    @Shadow
    private boolean shouldTargetNextNodeInDirection(Vec3 vec) {
        throw new AssertionError();
    }

    @Shadow
    protected abstract void doStuckDetection(Vec3 positionVec3);

    @Inject(method = "recomputePath", at = @At("HEAD"), cancellable = true)
    private void vbp$delayWhileAirborne(CallbackInfo ci) {
        if (REntity.on(ParityConfig.NATIVE_PATH_RECOMPUTE) && !this.canUpdatePath()) {
            this.hasDelayedRecomputation = true;
            ci.cancel();
        }
    }

    @Inject(method = "followThePath", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeFollowThePath(CallbackInfo ci) {
        if (!REntity.on(ParityConfig.NATIVE_WAYPOINT_ARRIVAL)) {
            return;
        }
        ci.cancel();
        Vec3 mobPos = this.getTempMobPos();
        this.maxDistanceToWaypoint = this.mob.getBbWidth() > 0.75F ? this.mob.getBbWidth() / 2.0F : 0.75F - this.mob.getBbWidth() / 2.0F;
        Vec3i currentNodePos = this.path.getNextNodePos();
        double centreOffset = ParityConfig.on(ParityConfig.NATIVE_FLOAT_CONSTANTS) ? 0.5 : ((int) (this.mob.getBbWidth() + 1.0F)) * 0.5;
        double xDistance = Math.abs(this.mob.getX() - (currentNodePos.getX() + centreOffset));
        double yDistance = Math.abs(this.mob.getY() - currentNodePos.getY());
        double zDistance = Math.abs(this.mob.getZ() - (currentNodePos.getZ() + centreOffset));
        boolean closeEnough = xDistance < this.maxDistanceToWaypoint && zDistance < this.maxDistanceToWaypoint
            && yDistance < this.vbp$maxVerticalDistanceToWaypoint();
        if (closeEnough || this.canCutCorner(this.path.getNextNode().type) && this.shouldTargetNextNodeInDirection(mobPos)) {
            this.path.advance();
        }
        this.doStuckDetection(mobPos);
    }

    /** Native getMaxVerticalDistanceToWaypoint: WaterBoundPathNavigation 0.5F, else 1.0F. */
    @Unique
    private float vbp$maxVerticalDistanceToWaypoint() {
        return (Object) this instanceof WaterBoundPathNavigation ? 0.5F : 1.0F;
    }
}
