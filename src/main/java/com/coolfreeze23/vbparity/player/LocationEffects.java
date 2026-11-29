package com.coolfreeze23.vbparity.player;

import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.effects.EnchantmentLocationBasedEffect;

/** VP-EN04 / VP-EN08: per-slot active location effects (native LivingEntity.activeLocationDependentEnchantments(slot)). */
public final class LocationEffects {
    private LocationEffects() {
    }

    /** Implemented by LivingEntity (LivingEntityLocationEffectsMixin). */
    public interface Holder {
        boolean vbp$collectingEquipment();

        Map<Enchantment, Set<EnchantmentLocationBasedEffect>> vbp$activeLocationEffects(EquipmentSlot slot);
    }
}
