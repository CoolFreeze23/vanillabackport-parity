package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Movement parts of the current game's Entity.
 * <ul>
 *   <li>VP-MV10 (native_move_details): a move of a block or more checks only the first 8 blocks for fall-reset blocks;
 *   a tiny move that nothing blocked is still applied; a piston push ignores the cobweb / powder snow / berry slowdown.</li>
 *   <li>VP-MV11 (native_bubble_columns): creative-flying players are not pushed or pulled by bubble columns.</li>
 *   <li>VP-MV16 (native_pose_priority): swimming starts only with water in the feet block.</li>
 * </ul>
 */
@Mixin(Entity.class)
public abstract class EntityMoveMixin {
    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
    private Vec3 vbp$fallResetLooksAhead8(Vec3 position, Vec3 movement, Operation<Vec3> original) {
        if (ParityConfig.NATIVE_MOVE_DETAILS.get()) {
            return position.add(movement.normalize().scale(Math.min(movement.length(), 8.0)));
        }
        return original.call(position, movement);
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;lengthSqr()D", ordinal = 1))
    private double vbp$tinyMovesApplied(Vec3 collided, Operation<Double> original, @Local(argsOnly = true) Vec3 requested) {
        double length = original.call(collided);
        if (ParityConfig.NATIVE_MOVE_DETAILS.get() && length <= 1.0E-7 && requested.lengthSqr() - length < 1.0E-7) {
            // Native: (movementLength > 1e-7 || delta.lengthSqr() - movementLength < 1e-7); still below the 1.0 fall check.
            return 2.0E-7;
        }
        return length;
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;multiply(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
    private Vec3 vbp$pistonIgnoresStuck(Vec3 movement, Vec3 multiplier, Operation<Vec3> original, @Local(argsOnly = true) MoverType type) {
        if (type == MoverType.PISTON && ParityConfig.NATIVE_MOVE_DETAILS.get()) {
            return movement;
        }
        return original.call(movement, multiplier);
    }

    @Inject(method = {"onAboveBubbleCol", "onInsideBubbleColumn"}, at = @At("HEAD"), cancellable = true)
    private void vbp$flyingIgnoresBubbles(boolean downwards, CallbackInfo ci) {
        if ((Object) this instanceof Player player && player.getAbilities().flying && ParityConfig.NATIVE_BUBBLE_COLUMNS.get()) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "updateSwimming", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;isUnderWater()Z", ordinal = 0))
    private boolean vbp$swimNeedsFeetWater(Entity self, Operation<Boolean> original) {
        boolean under = original.call(self);
        if (under && ParityConfig.NATIVE_POSE_PRIORITY.get()) {
            return self.level().getFluidState(self.blockPosition()).is(FluidTags.WATER);
        }
        return under;
    }
}
