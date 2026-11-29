package com.coolfreeze23.vbparity.animals.water;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * PAS-GW-07: port of native 26.2 {@code FollowPlayerRiddenEntityGoal}. A dolphin follows a boat (or a nautilus) whose
 * controlling player has moved horizontally since the last tick, and pushes 0.01 in the boat's direction without input.
 * Native {@code Entity.hasMovedHorizontallyRecently()} is the player's own position change since its previous tick
 * ({@code lastKnownSpeed}); for a rider that is the change from {@code xo/zo}, which 1.21.1 sets each riding tick.
 */
public class NativeFollowRiddenGoal extends Goal {
    private int timeToRecalcPath;
    private final PathfinderMob mob;
    private final Class<? extends Entity> entityTypeToFollow;
    @Nullable
    private Player following;
    private boolean inEntityDirection;

    public NativeFollowRiddenGoal(PathfinderMob mob, Class<? extends Entity> entityTypeToFollow) {
        this.mob = mob;
        this.entityTypeToFollow = entityTypeToFollow;
    }

    public Class<? extends Entity> followedType() {
        return this.entityTypeToFollow;
    }

    public static boolean hasMovedHorizontallyRecently(Entity entity) {
        double dx = entity.getX() - entity.xo;
        double dz = entity.getZ() - entity.zo;
        return Math.abs(Math.sqrt(dx * dx + dz * dz)) > 1.0E-5F;
    }

    @Override
    public boolean canUse() {
        if (this.following != null && hasMovedHorizontallyRecently(this.following)) {
            return true;
        }
        for (Entity entity : this.mob.level().getEntitiesOfClass(this.entityTypeToFollow, this.mob.getBoundingBox().inflate(5.0))) {
            if (entity.getControllingPassenger() instanceof Player controllingPlayer && hasMovedHorizontallyRecently(controllingPlayer)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isInterruptable() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.following != null && this.following.isPassenger() && hasMovedHorizontallyRecently(this.following);
    }

    @Override
    public void start() {
        for (Entity entity : this.mob.level().getEntitiesOfClass(this.entityTypeToFollow, this.mob.getBoundingBox().inflate(5.0))) {
            if (entity.getControllingPassenger() instanceof Player player) {
                this.following = player;
                break;
            }
        }
        this.timeToRecalcPath = 0;
        this.inEntityDirection = false;
    }

    @Override
    public void stop() {
        this.following = null;
    }

    @Override
    public void tick() {
        float speed = this.inEntityDirection ? 0.01F : 0.015F;
        this.mob.moveRelative(speed, new Vec3(this.mob.xxa, this.mob.yya, this.mob.zza));
        this.mob.move(MoverType.SELF, this.mob.getDeltaMovement());
        if (--this.timeToRecalcPath <= 0) {
            this.timeToRecalcPath = this.adjustedTickDelay(10);
            if (!this.inEntityDirection) {
                BlockPos behindEntityPos = this.following.blockPosition().relative(this.following.getDirection().getOpposite());
                behindEntityPos = behindEntityPos.offset(0, -1, 0);
                this.mob.getNavigation().moveTo(behindEntityPos.getX(), behindEntityPos.getY(), behindEntityPos.getZ(), 1.0);
                if (this.mob.distanceTo(this.following) < 4.0F) {
                    this.timeToRecalcPath = 0;
                    this.inEntityDirection = true;
                }
            } else {
                Direction direction = this.following.getMotionDirection();
                BlockPos goTo = this.following.blockPosition().relative(direction, 10);
                this.mob.getNavigation().moveTo(goTo.getX(), goTo.getY() - 1, goTo.getZ(), 1.0);
                if (this.mob.distanceTo(this.following) > 12.0F) {
                    this.timeToRecalcPath = 0;
                    this.inEntityDirection = false;
                }
            }
        }
    }
}
