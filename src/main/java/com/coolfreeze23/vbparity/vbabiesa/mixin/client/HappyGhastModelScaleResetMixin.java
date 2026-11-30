package com.coolfreeze23.vbparity.vbabiesa.mixin.client;

import com.blackgear.vanillabackport.client.level.model.entity.happy_ghast.HappyGhastModel;
import net.minecraft.client.model.geom.ModelPart;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.happy_ghast.HappyGhast;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native HappyGhastModel.setupAnim starts from the rest pose (Model.setupAnim resets every part), so the 0.9375 body
 * squeeze only shows while the ghast wears a harness. VanillaBackport's model never resets it: once any harnessed ghast
 * was drawn, every happy ghast and ghastling sharing the renderer stayed squeezed. Reset the body scale first.
 */
@Mixin(value = HappyGhastModel.class, remap = false)
public abstract class HappyGhastModelScaleResetMixin {
    @Shadow
    @Final
    private ModelPart body;

    @Inject(method = "setupAnim(Lcom/blackgear/vanillabackport/common/level/entities/mob/animal/happy_ghast/HappyGhast;FFFFF)V", at = @At("HEAD"))
    private void vbp$resetBodyScale(HappyGhast entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        this.body.xScale = 1.0F;
        this.body.yScale = 1.0F;
        this.body.zScale = 1.0F;
    }
}
