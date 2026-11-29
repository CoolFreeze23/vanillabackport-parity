package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.LocationEffects;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.effects.EnchantmentLocationBasedEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * VP-EN08 (native_equip_location_effects): the current game's Enchantment.runLocationChangedEffects and
 * stopLocationBasedEffects keep the active effects per equipment slot (two armour pieces with the same multi-slot
 * enchantment each activate and stack), and do nothing for an item with no slot.
 */
@Mixin(Enchantment.class)
public abstract class EnchantmentLocationMixin {
    @Shadow
    public abstract boolean matchingSlot(EquipmentSlot slot);

    @Shadow
    public abstract <T> List<T> getEffects(net.minecraft.core.component.DataComponentType<List<T>> component);

    @Inject(method = "runLocationChangedEffects", at = @At("HEAD"), cancellable = true)
    private void vbp$perSlot(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, LivingEntity entity, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_EQUIP_LOCATION_EFFECTS.get()) {
            return;
        }
        ci.cancel();
        EquipmentSlot slot = item.inSlot();
        if (slot == null) {
            return;
        }
        Enchantment self = (Enchantment) (Object) this;
        Map<Enchantment, Set<EnchantmentLocationBasedEffect>> active = ((LocationEffects.Holder) entity).vbp$activeLocationEffects(slot);
        if (!this.matchingSlot(slot)) {
            Set<EnchantmentLocationBasedEffect> effects = active.remove(self);
            if (effects != null) {
                effects.forEach(e -> e.onDeactivated(item, entity, entity.position(), enchantmentLevel));
            }
            return;
        }
        Set<EnchantmentLocationBasedEffect> effects = active.get(self);
        for (ConditionalEffect<EnchantmentLocationBasedEffect> filtered : this.getEffects(EnchantmentEffectComponents.LOCATION_CHANGED)) {
            EnchantmentLocationBasedEffect effect = filtered.effect();
            boolean wasActive = effects != null && effects.contains(effect);
            if (filtered.matches(Enchantment.locationContext(level, enchantmentLevel, entity, wasActive))) {
                if (!wasActive) {
                    if (effects == null) {
                        effects = new ObjectArraySet<>();
                        active.put(self, effects);
                    }
                    effects.add(effect);
                }
                effect.onChangedBlock(level, enchantmentLevel, item, entity, entity.position(), !wasActive);
            } else if (effects != null && effects.remove(effect)) {
                effect.onDeactivated(item, entity, entity.position(), enchantmentLevel);
            }
        }
        if (effects != null && effects.isEmpty()) {
            active.remove(self);
        }
    }

    @Inject(method = "stopLocationBasedEffects", at = @At("HEAD"), cancellable = true)
    private void vbp$stopPerSlot(int enchantmentLevel, EnchantedItemInUse item, LivingEntity entity, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_EQUIP_LOCATION_EFFECTS.get()) {
            return;
        }
        ci.cancel();
        EquipmentSlot slot = item.inSlot();
        if (slot == null) {
            return;
        }
        Set<EnchantmentLocationBasedEffect> effects = ((LocationEffects.Holder) entity).vbp$activeLocationEffects(slot).remove((Enchantment) (Object) this);
        if (effects != null) {
            for (EnchantmentLocationBasedEffect effect : effects) {
                effect.onDeactivated(item, entity, entity.position(), enchantmentLevel);
            }
        }
    }
}
