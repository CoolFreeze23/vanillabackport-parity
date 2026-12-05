package com.coolfreeze23.vbparity.fui.mixin;

import com.coolfreeze23.vbparity.fui.ElytraWings;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-ITEMS-06: native ElytraAnimationState, ticked at the end of LivingEntity.tick: the wing angles move 0.3 of the
 * way to their target each tick and are interpolated by the renderer (ElytraLayerWingsMixin). Only the client draws
 * them, so only client entities tick it.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityElytraWingsMixin implements ElytraWings {
    @Unique
    private float vbp$rotX;
    @Unique
    private float vbp$rotY;
    @Unique
    private float vbp$rotZ;
    @Unique
    private float vbp$rotXOld;
    @Unique
    private float vbp$rotYOld;
    @Unique
    private float vbp$rotZOld;

    @Inject(method = "tick", at = @At("TAIL"))
    private void vbp$tickElytraAnimation(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide()) {
            return;
        }
        this.vbp$rotXOld = this.vbp$rotX;
        this.vbp$rotYOld = this.vbp$rotY;
        this.vbp$rotZOld = this.vbp$rotZ;
        float targetXRot;
        float targetZRot;
        float targetYRot;
        if (self.isFallFlying()) {
            float ratio = 1.0F;
            Vec3 movement = self.getDeltaMovement();
            if (movement.y < 0.0) {
                Vec3 vec = movement.normalize();
                ratio = 1.0F - (float) Math.pow(-vec.y, 1.5);
            }
            targetXRot = Mth.lerp(ratio, (float) (Math.PI / 12), (float) (Math.PI / 9));
            targetZRot = Mth.lerp(ratio, (float) (-Math.PI / 12), (float) (-Math.PI / 2));
            targetYRot = 0.0F;
        } else if (self.isCrouching()) {
            targetXRot = (float) (Math.PI * 2.0 / 9.0);
            targetZRot = (float) (-Math.PI / 4);
            targetYRot = 0.08726646F;
        } else {
            targetXRot = (float) (Math.PI / 12);
            targetZRot = (float) (-Math.PI / 12);
            targetYRot = 0.0F;
        }
        this.vbp$rotX = this.vbp$rotX + (targetXRot - this.vbp$rotX) * 0.3F;
        this.vbp$rotY = this.vbp$rotY + (targetYRot - this.vbp$rotY) * 0.3F;
        this.vbp$rotZ = this.vbp$rotZ + (targetZRot - this.vbp$rotZ) * 0.3F;
    }

    @Override
    public float vbp$elytraRotX(float partialTicks) {
        return Mth.lerp(partialTicks, this.vbp$rotXOld, this.vbp$rotX);
    }

    @Override
    public float vbp$elytraRotY(float partialTicks) {
        return Mth.lerp(partialTicks, this.vbp$rotYOld, this.vbp$rotY);
    }

    @Override
    public float vbp$elytraRotZ(float partialTicks) {
        return Mth.lerp(partialTicks, this.vbp$rotZOld, this.vbp$rotZ);
    }
}
