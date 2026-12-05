package com.coolfreeze23.vbparity.rem.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.rem.particle.DragonBreathPower;
import com.coolfreeze23.vbparity.rem.particle.DragonBreathPowers;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.AreaEffectCloud;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of {@link DragonBreathPowers}. */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientDragonBreath {
    private ClientDragonBreath() {
    }

    private static final Int2ObjectMap<DragonBreathPower> CLOUDS = new Int2ObjectOpenHashMap<>();

    @SubscribeEvent
    static void clientSetup(FMLClientSetupEvent event) {
        DragonBreathPowers.setClientHandlers(ClientDragonBreath::particles, ClientDragonBreath::cloud);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> CLOUDS.clear());
    }

    private static void particles(DragonBreathPowers.Particles payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            connection.handleParticleEvent(payload.toPacket());
        }
    }

    private static void cloud(DragonBreathPowers.CloudPower payload) {
        if (Float.isNaN(payload.power())) {
            CLOUDS.remove(payload.entityId());
        } else {
            CLOUDS.put(payload.entityId(), new DragonBreathPower(payload.power()));
        }
    }

    /** A client cloud's particle with the power the server sent; anything else unchanged. */
    public static ParticleOptions cloudParticle(AreaEffectCloud cloud, ParticleOptions particle) {
        if (particle != ParticleTypes.DRAGON_BREATH || !cloud.level().isClientSide || CLOUDS.isEmpty() || !DragonBreathPower.on()) {
            return particle;
        }
        DragonBreathPower power = CLOUDS.get(cloud.getId());
        return power != null ? power : particle;
    }
}
