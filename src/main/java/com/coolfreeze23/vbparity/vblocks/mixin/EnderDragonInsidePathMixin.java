package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VBLK-X01: native EnderDragon.aiStep applies the inside-block effects on the server after its flight move. */
@Mixin(EnderDragon.class)
public abstract class EnderDragonInsidePathMixin {
    @Inject(method = "aiStep", at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", ordinal = 0, shift = At.Shift.AFTER),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", ordinal = 1, shift = At.Shift.AFTER)})
    private void vbp$applyAfterMove(CallbackInfo ci) {
        EnderDragon self = (EnderDragon) (Object) this;
        if (InsidePathEntity.on() && !self.level().isClientSide) {
            ((InsidePathEntity) self).vbp$applyEffectsFromBlocks();
        }
    }
}
