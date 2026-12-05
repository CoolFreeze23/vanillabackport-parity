package com.coolfreeze23.vbparity.lmobs;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeAttributes;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;

/**
 * SYS-19 for modded animals. In the current game every animal built from {@code Animal.createAnimalAttributes()} has
 * {@code tempt_range} 10, and tempt goals and the tempting sensor read it. Vanilla animals get it by id
 * ({@link NativeAttributes}); an animal from another mod is only known by its class, which the attribute events do not
 * expose, so its attribute supplier is extended when the first entity of that type is built: an {@link Animal} that is not
 * an {@link Enemy} (the hoglin pattern: an animal with monster attributes) and has no {@code tempt_range} of its own gets
 * the native default.
 */
public final class ModdedTemptRange {
    private static final Map<EntityType<?>, AttributeSupplier> EXTENDED = new ConcurrentHashMap<>();

    private ModdedTemptRange() {
    }

    /** The supplier a new entity of {@code type} is built from. */
    public static AttributeSupplier supplierFor(LivingEntity entity, EntityType<?> type, AttributeSupplier original) {
        if (!(entity instanceof Animal) || entity instanceof Enemy || !ParityConfig.on(ParityConfig.NATIVE_ATTRIBUTES)) {
            return original;
        }
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if ("minecraft".equals(id.getNamespace())) {
            return original; // the native list by id (NativeAttributes)
        }
        Holder<Attribute> tempt = NativeAttributes.temptRange();
        if (tempt == null || original.hasAttribute(tempt)) {
            return original;
        }
        return EXTENDED.computeIfAbsent(type, t -> new AttributeSupplier.Builder(original).add(tempt, 10.0).build());
    }
}
