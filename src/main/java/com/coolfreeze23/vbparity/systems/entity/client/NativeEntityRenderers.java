package com.coolfreeze23.vbparity.systems.entity.client;

import com.blackgear.vanillabackport.client.level.renderer.entity.CustomBoatRenderer;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Renderers for the native per-wood boats, the split potions and the mannequin (SYS-30). */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NativeEntityRenderers {
    private NativeEntityRenderers() {
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        NativeEntityTypes.boatTypes().values().forEach(t -> event.registerEntityRenderer((EntityType<Boat>) t, ctx -> new BoatRenderer(ctx, false)));
        NativeEntityTypes.chestBoatTypes().values().forEach(t -> event.registerEntityRenderer((EntityType<Boat>) t, ctx -> new BoatRenderer(ctx, true)));
        NativeEntityTypes.customBoatTypes().values().forEach(t -> event.registerEntityRenderer((EntityType<Boat>) t, ctx -> new CustomBoatRenderer(ctx, false)));
        NativeEntityTypes.customChestBoatTypes().values().forEach(t -> event.registerEntityRenderer((EntityType<Boat>) t, ctx -> new CustomBoatRenderer(ctx, true)));
        if (NativeEntityTypes.SPLASH_POTION != null) {
            event.registerEntityRenderer((EntityType<ThrownPotion>) NativeEntityTypes.SPLASH_POTION, ThrownItemRenderer::new);
        }
        if (NativeEntityTypes.LINGERING_POTION != null) {
            event.registerEntityRenderer((EntityType<ThrownPotion>) NativeEntityTypes.LINGERING_POTION, ThrownItemRenderer::new);
        }
        if (NativeEntityTypes.MANNEQUIN != null) {
            event.registerEntityRenderer(NativeEntityTypes.MANNEQUIN, MannequinRenderer::new);
        }
    }
}
