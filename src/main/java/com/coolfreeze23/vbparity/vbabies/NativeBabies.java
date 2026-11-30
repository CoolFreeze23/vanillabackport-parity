package com.coolfreeze23.vbparity.vbabies;

import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import org.jetbrains.annotations.Nullable;

/**
 * CL-11: native baby models for the mobs not covered by the variants work. {@link BabyRendering#create} falls back to
 * this for every renderer it does not handle itself.
 */
public final class NativeBabies {
    private NativeBabies() {
    }

    @Nullable
    public static BabyRendering.Kit create(LivingEntityRenderer<?, ?> renderer, EntityRendererProvider.Context context, EntityModel<?> vanillaModel) {
        if (renderer.getClass() == net.minecraft.client.renderer.entity.RabbitRenderer.class) {
            return com.coolfreeze23.vbparity.vmodels.rabbit.NativeRabbitRendering.kit(context);
        }
        BabyRendering.Kit humanoid = com.coolfreeze23.vbparity.vbabies.humanoid.HumanoidBabies.create(renderer, context);
        if (humanoid != null) {
            return humanoid;
        }
        return com.coolfreeze23.vbparity.vbabiesa.NativeBabiesA.create(renderer, context, vanillaModel);
    }
}
