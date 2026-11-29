package com.coolfreeze23.vbparity.vblocks;

import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * VBLK-P04: native SoundType.SPAWNER (1.0, 1.0, block.spawner.break/step/place/hit/fall). The events are
 * registered only if no other mod registered them; the sound type is built from whichever registration exists.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class VBlockSounds {
    public static final ResourceLocation SPAWNER_BREAK = ResourceLocation.withDefaultNamespace("block.spawner.break");
    public static final ResourceLocation SPAWNER_STEP = ResourceLocation.withDefaultNamespace("block.spawner.step");
    public static final ResourceLocation SPAWNER_PLACE = ResourceLocation.withDefaultNamespace("block.spawner.place");
    public static final ResourceLocation SPAWNER_HIT = ResourceLocation.withDefaultNamespace("block.spawner.hit");
    public static final ResourceLocation SPAWNER_FALL = ResourceLocation.withDefaultNamespace("block.spawner.fall");
    private static final List<ResourceLocation> IDS = List.of(SPAWNER_BREAK, SPAWNER_STEP, SPAWNER_PLACE, SPAWNER_HIT, SPAWNER_FALL);
    private static SoundType spawner;

    private VBlockSounds() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerSounds(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.SOUND_EVENT)) {
            return;
        }
        Registry<SoundEvent> registry = event.getRegistry(Registries.SOUND_EVENT);
        for (ResourceLocation id : IDS) {
            if (!registry.containsKey(id)) {
                event.register(Registries.SOUND_EVENT, id, () -> SoundEvent.createVariableRangeEvent(id));
            }
        }
    }

    private static SoundEvent sound(ResourceLocation id) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(id);
        return event != null ? event : SoundEvent.createVariableRangeEvent(id);
    }

    public static SoundType spawner() {
        SoundType type = spawner;
        if (type == null) {
            type = new SoundType(1.0F, 1.0F, sound(SPAWNER_BREAK), sound(SPAWNER_STEP), sound(SPAWNER_PLACE), sound(SPAWNER_HIT), sound(SPAWNER_FALL));
            spawner = type;
        }
        return type;
    }
}
