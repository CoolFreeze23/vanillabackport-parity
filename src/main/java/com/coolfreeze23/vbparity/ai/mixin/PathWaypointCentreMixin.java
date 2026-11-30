package com.coolfreeze23.vbparity.ai.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Vec3i;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native PathNavigation.followThePath: a mob reaches its next node when its x and z are strictly closer than
 * maxDistanceToWaypoint to the node's block centre (node + 0.5). The game here tests a centre of node + 1.0 for mobs
 * at least 1 block wide and accepts an exact tie (<=); this restores the centre and the strict test.
 */
@Mixin(PathNavigation.class)
public abstract class PathWaypointCentreMixin {
    @Shadow
    @Final
    protected Mob mob;
    @Shadow
    protected Path path;
    @Shadow
    protected float maxDistanceToWaypoint;

    @WrapOperation(method = "followThePath", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(D)D", ordinal = 0))
    private double vbp$nativeXDistance(double value, Operation<Double> original) {
        if (!ParityConfig.NATIVE_FLOAT_CONSTANTS.get()) {
            return original.call(value);
        }
        Vec3i node = this.path.getNextNodePos();
        return this.vbp$strict(Math.abs(this.mob.getX() - ((double) node.getX() + 0.5)));
    }

    @WrapOperation(method = "followThePath", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(D)D", ordinal = 2))
    private double vbp$nativeZDistance(double value, Operation<Double> original) {
        if (!ParityConfig.NATIVE_FLOAT_CONSTANTS.get()) {
            return original.call(value);
        }
        Vec3i node = this.path.getNextNodePos();
        return this.vbp$strict(Math.abs(this.mob.getZ() - ((double) node.getZ() + 0.5)));
    }

    /** The caller tests distance <= max; the native test is distance < max, so an exact tie must fail. */
    @Unique
    private double vbp$strict(double distance) {
        return distance == (double) this.maxDistanceToWaypoint ? Math.nextUp(distance) : distance;
    }
}
