package com.coolfreeze23.vbparity.vbabiesa;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import com.coolfreeze23.vbparity.vclient.VClientContent;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * CL-11: the native 26.2 {@code entity.baby_horse.*} sound events (SoundEvents.HORSE_*_BABY). Native plays them for
 * foals: Horse ambient/angry/breathe/death/eat/hurt, and AbstractHorse land/step for every foal that does not
 * override those (horse, donkey, mule, skeleton and zombie horse, camel land). Registered only when absent.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class BabyHorseSounds {
    private BabyHorseSounds() {
    }

    public static final ResourceLocation AMBIENT = id("ambient");
    public static final ResourceLocation ANGRY = id("angry");
    public static final ResourceLocation BREATHE = id("breathe");
    public static final ResourceLocation DEATH = id("death");
    public static final ResourceLocation EAT = id("eat");
    public static final ResourceLocation HURT = id("hurt");
    public static final ResourceLocation LAND = id("land");
    public static final ResourceLocation STEP = id("step");
    public static final List<ResourceLocation> IDS = List.of(AMBIENT, ANGRY, BREATHE, DEATH, EAT, HURT, LAND, STEP);

    private static ResourceLocation id(String name) {
        return ResourceLocation.withDefaultNamespace("entity.baby_horse." + name);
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

    /** The baby sound for {@code entity} when it is a foal and the switch is on, else {@code adult}. */
    public static SoundEvent pick(LivingEntity entity, SoundEvent adult, ResourceLocation baby) {
        return entity.isBaby() && Switch.on(ParityConfig.NATIVE_BABY_MODELS) ? VClientContent.sound(baby) : adult;
    }
}
