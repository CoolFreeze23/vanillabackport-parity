package com.coolfreeze23.vbparity.sweep.sys;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * WILD-24 / TPHYS-BE01: the native {@code minecraft:bounce} game event (26.2 {@code GameEvent.BOUNCE}: notification radius
 * 16, vibration frequency 2 via NeoForge's {@code vibration_frequencies} data map, in {@code #vibrations} and
 * {@code #warden_can_listen} but not in {@code #ignore_vibrations_sneaking}), registered only if absent. Bounces emit it
 * where native does ({@code Entity.restituteMovementAfterCollisions}); 1.21.1 has no such event, so the earlier ports
 * emitted {@code hit_ground}.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class BounceGameEvent {
    public static final ResourceKey<GameEvent> KEY = ResourceKey.create(Registries.GAME_EVENT, ResourceLocation.withDefaultNamespace("bounce"));

    private BounceGameEvent() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.GAME_EVENT) && !BuiltInRegistries.GAME_EVENT.containsKey(KEY.location())) {
            event.register(Registries.GAME_EVENT, KEY.location(), () -> new GameEvent(16));
        }
    }

    /** The event a bounce emits: minecraft:bounce (whoever registered it) with the switch on, else hit_ground. */
    public static Holder<GameEvent> event() {
        if (ParityConfig.on(ParityConfig.NATIVE_BOUNCE_GAME_EVENT)) {
            Holder<GameEvent> bounce = BuiltInRegistries.GAME_EVENT.getHolder(KEY).orElse(null);
            if (bounce != null) {
                return bounce;
            }
        }
        return GameEvent.HIT_GROUND;
    }
}
