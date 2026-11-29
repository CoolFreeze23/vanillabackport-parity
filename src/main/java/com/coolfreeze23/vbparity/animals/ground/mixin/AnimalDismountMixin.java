package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.happy_ghast.HappyGhast;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

/**
 * PAS-FA-16: native Animal.getDismountLocationForPassenger: the pig's side-dismount search for every animal. Pig,
 * horses and striders keep their own overrides; the happy ghast natively keeps the top-of-box default.
 */
@Mixin(Animal.class)
public abstract class AnimalDismountMixin extends AgeableMob {
    protected AnimalDismountMixin(EntityType<? extends AgeableMob> type, Level level) {
        super(type, level);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (!ParityConfig.NATIVE_ANIMAL_DISMOUNT.get() || (Object) this instanceof HappyGhast) {
            return super.getDismountLocationForPassenger(passenger);
        }
        Direction forward = this.getMotionDirection();
        if (forward.getAxis() == Direction.Axis.Y) {
            return super.getDismountLocationForPassenger(passenger);
        }
        int[][] offsets = DismountHelper.offsetsForDirection(forward);
        BlockPos vehiclePos = this.blockPosition();
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();
        for (Pose pose : passenger.getDismountPoses()) {
            AABB box = passenger.getLocalBoundsForPose(pose);
            for (int[] offset : offsets) {
                target.set(vehiclePos.getX() + offset[0], vehiclePos.getY(), vehiclePos.getZ() + offset[1]);
                double floor = this.level().getBlockFloorHeight(target);
                if (DismountHelper.isBlockFloorValid(floor)) {
                    Vec3 location = Vec3.upFromBottomCenterOf(target, floor);
                    if (DismountHelper.canDismountTo(this.level(), passenger, box.move(location))) {
                        passenger.setPose(pose);
                        return location;
                    }
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }
}
