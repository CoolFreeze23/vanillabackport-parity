package com.coolfreeze23.vbparity.vmodels.rabbit;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import net.minecraft.ChatFormatting;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Rabbit;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/** CL-11/CL-12: native rabbit models and textures (native RabbitRenderer: AgeableMobRenderer with adult and baby models). */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NativeRabbitRendering {
    private NativeRabbitRendering() {
    }

    public static final ModelLayerLocation ADULT = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", "rabbit_native"), "main");
    public static final ModelLayerLocation BABY = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", "rabbit_baby"), "main");

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ADULT, NativeRabbitModel::createAdultLayer);
        event.registerLayerDefinition(BABY, NativeRabbitModel::createBabyLayer);
    }

    public static BabyRendering.Kit kit(EntityRendererProvider.Context context) {
        NativeRabbitModel adult = new NativeRabbitModel(context.bakeLayer(ADULT), false);
        NativeRabbitModel baby = new NativeRabbitModel(context.bakeLayer(BABY), true);
        return new BabyRendering.Kit() {
            @Override
            public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                if (entity.isBaby()) {
                    return ParityConfig.NATIVE_BABY_MODELS.get() ? baby : null;
                }
                return ParityConfig.NATIVE_MOB_MODELS.get() ? adult : null;
            }
        };
    }

    /** Native texture for this rabbit, or null to keep the 1.21.1 one. */
    @Nullable
    public static ResourceLocation texture(Rabbit rabbit) {
        boolean baby = rabbit.isBaby();
        if (baby ? !ParityConfig.NATIVE_BABY_MODELS.get() : !ParityConfig.NATIVE_MOB_MODELS.get()) {
            return null;
        }
        String name;
        if ("Toast".equals(ChatFormatting.stripFormatting(rabbit.getName().getString()))) {
            name = "toast";
        } else {
            name = switch (rabbit.getVariant()) {
                case BROWN -> "brown";
                case WHITE -> "white";
                case BLACK -> "black";
                case WHITE_SPLOTCHED -> "white_splotched";
                case GOLD -> "gold";
                case SALT -> "salt";
                case EVIL -> "caerbannog";
            };
        }
        return ResourceLocation.withDefaultNamespace("textures/entity/rabbit/rabbit_" + name + (baby ? "_baby" : "") + ".png");
    }
}
