package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-P08: native AbstractBoat.tick applies block effects twice right after its move and before tickBubbleColumn,
 * so a bubble column sets and consumes its flag and timer in the same tick. The later 1.21.1 checkInsideBlocks() call is
 * skipped for boats by EntityInsidePathMixin.
 */
@Mixin(Boat.class)
public abstract class BoatInsideEffectsOrderMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/Boat;tickBubbleColumn()V"))
    private void vbp$applyBeforeBubbleColumn(CallbackInfo ci) {
        if (InsidePathEntity.on()) {
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocks();
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocks();
        }
    }
}
