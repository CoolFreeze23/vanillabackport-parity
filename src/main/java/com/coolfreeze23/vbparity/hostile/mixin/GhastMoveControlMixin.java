package com.coolfreeze23.vbparity.hostile.mixin;

import com.blackgear.vanillabackport.core.util.Utilities;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-S05 and HOS-C07, ghast movement as in the current game ({@code Ghast.GhastMoveControl} with careful = false):
 * the impulse is {@code flying_speed * 5 / 3} (0.06 by default, so 0.1 as before), and the reachability test sweeps the
 * block collision shapes along the whole move, destination included, ignoring entities and blocks the ghast is already in.
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Ghast$GhastMoveControl")
public abstract class GhastMoveControlMixin extends MoveControl {
    @Shadow
    @Final
    private Ghast ghast;

    private GhastMoveControlMixin(Mob mob) {
        super(mob);
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
    private double vbp$flyingSpeed(double impulse) {
        if (ParityConfig.NATIVE_GHAST_MOVEMENT.get()) {
            AttributeInstance speed = this.ghast.getAttribute(Attributes.FLYING_SPEED);
            if (speed != null) {
                return speed.getValue() * 5.0 / 3.0;
            }
        }
        return impulse;
    }

    @Inject(method = "canReach", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCanReach(Vec3 direction, int length, CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_GHAST_MOVEMENT.get()) {
            return;
        }
        Vec3 travel = new Vec3(this.wantedX - this.ghast.getX(), this.wantedY - this.ghast.getY(), this.wantedZ - this.ghast.getZ());
        AABB aabb = this.ghast.getBoundingBox();
        AABB aabbAtDestination = aabb.move(travel);
        Vec3 start = this.ghast.position();
        Vec3 end = start.add(travel);
        cir.setReturnValue(Utilities.PositionUtils.forEachBlockIntersectedBetween(start, end, aabbAtDestination,
            (pos, i) -> Utilities.CollisionUtils.intersects(aabb, pos) || this.vbp$blockTraversalPossible(this.ghast.level(), start, end, pos)));
    }

    /** Native {@code blockTraversalPossible} with precise collisions and careful = false. */
    @Unique
    private boolean vbp$blockTraversalPossible(BlockGetter level, Vec3 start, Vec3 end, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return true;
        }
        return !Utilities.CollisionUtils.collidedWithShapeMovingFrom(this.ghast, start, end,
            state.getCollisionShape(level, pos).move(pos.getX(), pos.getY(), pos.getZ()).toAabbs());
    }
}
