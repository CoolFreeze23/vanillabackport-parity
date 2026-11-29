package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-FA-15: native rabbits keep their jump speed while the move control is in its JUMPING phase. */
@Mixin(targets = "net.minecraft.world.entity.animal.Rabbit$RabbitMoveControl")
public abstract class RabbitMoveControlMixin extends MoveControl {
    protected RabbitMoveControlMixin(Mob mob) {
        super(mob);
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Rabbit$RabbitMoveControl;hasWanted()Z"))
    private boolean vbp$orJumping(boolean hasWanted) {
        return hasWanted || ParityConfig.NATIVE_RABBIT_HOPS.get() && this.operation == MoveControl.Operation.JUMPING;
    }
}
