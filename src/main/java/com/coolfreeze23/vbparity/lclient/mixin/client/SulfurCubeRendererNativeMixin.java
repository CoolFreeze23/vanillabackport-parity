package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.blackgear.vanillabackport.client.level.model.entity.sulfur_cube.SulfurCubeModel;
import com.blackgear.vanillabackport.client.level.renderer.entity.mob.SulfurCubeRenderer;
import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.lclient.LClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 AbstractCubeMobRenderer.getShadowRadius: size x 0.25, without the age and scale factors of MobRenderer and
 * LivingEntityRenderer (switch native_mob_models). VB's 0.25 x size went through both, so a baby sulfur cube's shadow
 * was half the native one and a scaled cube's shadow grew with the scale attribute. The radius is divided by the factors
 * 1.21.1 multiplies in afterwards.
 */
@Mixin(SulfurCubeRenderer.class)
public abstract class SulfurCubeRendererNativeMixin extends MobRenderer<SulfurCube, SulfurCubeModel> {
    protected SulfurCubeRendererNativeMixin(EntityRendererProvider.Context context, SulfurCubeModel model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(
        method = "render(Lcom/blackgear/vanillabackport/common/level/entities/mob/monster/sulfur_cube/SulfurCube;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
        at = @At(value = "FIELD", target = "Lcom/blackgear/vanillabackport/client/level/renderer/entity/mob/SulfurCubeRenderer;shadowRadius:F", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER)
    )
    private void vbp$nativeShadow(SulfurCube cube, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffer, int light, CallbackInfo ci) {
        if (!LClient.mobModels()) {
            return;
        }
        float factor = cube.getAgeScale() * cube.getScale();
        if (factor > 0.0F) {
            this.shadowRadius = 0.25F * cube.getSize() / factor;
        }
    }
}
