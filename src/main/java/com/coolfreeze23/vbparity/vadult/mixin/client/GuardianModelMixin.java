package com.coolfreeze23.vbparity.vadult.mixin.client;

import com.coolfreeze23.vbparity.vadult.AdultModels;
import net.minecraft.client.model.GuardianModel;
import net.minecraft.world.entity.monster.Guardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native GuardianRenderer extracts the eye target with the frame's partial tick (eye positions and view vector), so
 * the eye glides; 1.21.1 reads them at partial tick 0 and the eye steps once per tick.
 */
@Mixin(GuardianModel.class)
public abstract class GuardianModelMixin {
    @Unique
    private float vbp$partial;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/monster/Guardian;FFFFF)V", at = @At("HEAD"))
    private void vbp$capturePartial(Guardian entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        this.vbp$partial = AdultModels.on() ? ageInTicks - (float) entity.tickCount : 0.0F;
    }

    @ModifyArg(method = "setupAnim(Lnet/minecraft/world/entity/monster/Guardian;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"))
    private float vbp$eyePartial(float partial) {
        return this.vbp$partial;
    }

    @ModifyArg(method = "setupAnim(Lnet/minecraft/world/entity/monster/Guardian;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Guardian;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"))
    private float vbp$ownEyePartial(float partial) {
        return this.vbp$partial;
    }

    @ModifyArg(method = "setupAnim(Lnet/minecraft/world/entity/monster/Guardian;FFFFF)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Guardian;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private float vbp$viewPartial(float partial) {
        return this.vbp$partial;
    }
}
