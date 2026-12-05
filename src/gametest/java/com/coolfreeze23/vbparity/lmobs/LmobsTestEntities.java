package com.coolfreeze23.vbparity.lmobs;

import com.coolfreeze23.vbparity.VBParity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Cow;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Test-only entity types (GameTest source set, not in the jar): an animal registered by "another mod", with the
 * attributes a 1.21.1 mod gives it (no tempt_range).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class LmobsTestEntities {
    public static final ResourceLocation MODDED_ANIMAL_ID = ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "lmobs_test_animal");
    public static EntityType<Cow> moddedAnimal;

    private LmobsTestEntities() {
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.ENTITY_TYPE, helper -> {
            moddedAnimal = EntityType.Builder.<Cow>of(Cow::new, MobCategory.CREATURE).sized(0.9F, 1.4F).clientTrackingRange(10)
                .build(MODDED_ANIMAL_ID.toString());
            helper.register(MODDED_ANIMAL_ID, moddedAnimal);
        });
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(moddedAnimal, Cow.createAttributes().build());
    }
}
