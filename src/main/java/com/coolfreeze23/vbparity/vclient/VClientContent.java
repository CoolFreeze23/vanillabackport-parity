package com.coolfreeze23.vbparity.vclient;

import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Sound events the current game has for vanilla content and 1.21.1 lacks. Registered only when no other mod has
 * registered the same id; code always looks them up by id, so it works with whichever registration exists.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class VClientContent {
    private VClientContent() {
    }

    /** CL-01: native {@code SoundEvents.BUBBLE_POP}. */
    public static final ResourceLocation BUBBLE_POP = ResourceLocation.withDefaultNamespace("ui.hud.bubble_pop");

    /** CL-15: native {@code SoundType.IRON}, and the four copper note-block trumpets. */
    public static final ResourceLocation IRON_BREAK = ResourceLocation.withDefaultNamespace("block.iron.break");
    public static final ResourceLocation IRON_STEP = ResourceLocation.withDefaultNamespace("block.iron.step");
    public static final ResourceLocation IRON_PLACE = ResourceLocation.withDefaultNamespace("block.iron.place");
    public static final ResourceLocation IRON_HIT = ResourceLocation.withDefaultNamespace("block.iron.hit");
    public static final ResourceLocation IRON_FALL = ResourceLocation.withDefaultNamespace("block.iron.fall");
    public static final ResourceLocation TRUMPET = ResourceLocation.withDefaultNamespace("block.note_block.trumpet");
    public static final ResourceLocation TRUMPET_EXPOSED = ResourceLocation.withDefaultNamespace("block.note_block.trumpet_exposed");
    public static final ResourceLocation TRUMPET_WEATHERED = ResourceLocation.withDefaultNamespace("block.note_block.trumpet_weathered");
    public static final ResourceLocation TRUMPET_OXIDIZED = ResourceLocation.withDefaultNamespace("block.note_block.trumpet_oxidized");

    public static final List<ResourceLocation> SOUND_IDS = List.of(
        BUBBLE_POP, IRON_BREAK, IRON_STEP, IRON_PLACE, IRON_HIT, IRON_FALL,
        TRUMPET, TRUMPET_EXPOSED, TRUMPET_WEATHERED, TRUMPET_OXIDIZED);

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerSounds(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.SOUND_EVENT)) {
            return;
        }
        Registry<SoundEvent> registry = event.getRegistry(Registries.SOUND_EVENT);
        for (ResourceLocation id : SOUND_IDS) {
            // Native registers all of these with SoundEvents.register(String) / registerForHolder: variable range.
            if (!registry.containsKey(id)) {
                event.register(Registries.SOUND_EVENT, id, () -> SoundEvent.createVariableRangeEvent(id));
            }
        }
    }

    /** The registered event for {@code id} (ours or another mod's), or a free-standing one if none is registered. */
    public static SoundEvent sound(ResourceLocation id) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.get(id);
        return event != null ? event : SoundEvent.createVariableRangeEvent(id);
    }
}
