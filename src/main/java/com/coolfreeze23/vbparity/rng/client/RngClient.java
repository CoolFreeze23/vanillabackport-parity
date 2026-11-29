package com.coolfreeze23.vbparity.rng.client;

import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client registrations of the engine round (model layers). */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RngClient {
    public static final ModelLayerLocation ZOMBIE_HORSE_BABY = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", "zombie_horse_baby"), "main");
    public static final ResourceLocation ZOMBIE_HORSE_BABY_TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_zombie_baby.png");

    private RngClient() {
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ZOMBIE_HORSE_BABY, BabyZombieHorseModel::createBodyLayer);
    }
}
