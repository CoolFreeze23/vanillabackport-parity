package com.coolfreeze23.vbparity.undead.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-Z05: native DoorInteractGoal.canUse works with any navigation that can walk on the ground (GoalUtils asks
 * canNavigateGround()) and reads the path from it. 1.21.1 requires and casts to GroundPathNavigation, so a drowned on
 * its amphibious navigation (HOS-Z06) never found its door. Native body for that case only.
 */
@Mixin(DoorInteractGoal.class)
public abstract class DoorInteractGoalAmphibiousMixin {
    @Shadow
    protected Mob mob;

    @Shadow
    protected BlockPos doorPos;

    @Shadow
    protected boolean hasDoor;

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void vbp$amphibiousCanUse(CallbackInfoReturnable<Boolean> cir) {
        if (!(this.mob instanceof Drowned) || !(this.mob.getNavigation() instanceof AmphibiousPathNavigation navigation)) {
            return;
        }
        if (!this.mob.horizontalCollision) {
            cir.setReturnValue(false);
            return;
        }
        Path path = navigation.getPath();
        if (path != null && !path.isDone()) {
            for (int i = 0; i < Math.min(path.getNextNodeIndex() + 2, path.getNodeCount()); i++) {
                Node node = path.getNode(i);
                this.doorPos = new BlockPos(node.x, node.y + 1, node.z);
                if (!(this.mob.distanceToSqr(this.doorPos.getX(), this.mob.getY(), this.doorPos.getZ()) > 2.25)) {
                    this.hasDoor = DoorBlock.isWoodenDoor(this.mob.level(), this.doorPos);
                    if (this.hasDoor) {
                        cir.setReturnValue(true);
                        return;
                    }
                }
            }
            this.doorPos = this.mob.blockPosition().above();
            this.hasDoor = DoorBlock.isWoodenDoor(this.mob.level(), this.doorPos);
            cir.setReturnValue(this.hasDoor);
        } else {
            cir.setReturnValue(false);
        }
    }
}
