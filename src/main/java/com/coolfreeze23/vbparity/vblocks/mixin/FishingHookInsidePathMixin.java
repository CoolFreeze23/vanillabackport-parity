package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VBLK-X01: native FishingHook.tick calls applyEffectsFromBlocks right after its move. */
@Mixin(net.minecraft.world.entity.projectile.FishingHook.class)
public abstract class FishingHookInsidePathMixin {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/FishingHook;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
        ordinal = 0, shift = At.Shift.AFTER))
    private void vbp$applyAfterMove(CallbackInfo ci) {
        if (InsidePathEntity.on()) {
            ((InsidePathEntity) this).vbp$applyEffectsFromBlocks();
        }
    }
}
