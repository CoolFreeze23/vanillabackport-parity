package com.coolfreeze23.vbparity.animals.water.client;

import com.coolfreeze23.vbparity.animals.water.client.model.BabyDolphinModel;
import com.coolfreeze23.vbparity.animals.water.client.model.BabySquidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** PAS-GW-04: native baby squid, glow squid and dolphin models and textures. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WaterBabyClient {
    public static final ModelLayerLocation SQUID_BABY = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", "squid_baby"), "main");
    public static final ModelLayerLocation DOLPHIN_BABY = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", "dolphin_baby"), "main");
    public static final ResourceLocation SQUID_BABY_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/squid/squid_baby.png");
    public static final ResourceLocation GLOW_SQUID_BABY_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/squid/glow_squid_baby.png");
    public static final ResourceLocation DOLPHIN_BABY_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/dolphin/dolphin_baby.png");

    private WaterBabyClient() {
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SQUID_BABY, BabySquidModel::createBodyLayer);
        event.registerLayerDefinition(DOLPHIN_BABY, BabyDolphinModel::createBodyLayer);
    }
}
