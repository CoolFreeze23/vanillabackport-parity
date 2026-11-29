package com.coolfreeze23.vbparity.etrade.client;

import com.coolfreeze23.vbparity.etrade.golden.GoldenDandelion;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Client providers for the native pause/reset_mob_growth particles (only for the types the add-on registered). */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ETradeClient {
    private ETradeClient() {
    }

    @SubscribeEvent
    static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        if (GoldenDandelion.ownPause != null) {
            event.registerSpriteSet(GoldenDandelion.ownPause, sprites -> new MobGrowthParticle.Provider(sprites, false));
        }
        if (GoldenDandelion.ownReset != null) {
            event.registerSpriteSet(GoldenDandelion.ownReset, sprites -> new MobGrowthParticle.Provider(sprites, true));
        }
    }
}
