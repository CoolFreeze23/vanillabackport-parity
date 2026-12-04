package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.LocationEffects;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import it.unimi.dsi.fastutil.objects.Reference2ObjectArrayMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.effects.EnchantmentLocationBasedEffect;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-EN04 / VP-EN08 (native_equip_location_effects), the LivingEntity side.
 * <ul>
 *   <li>On an equipment change, location-based enchantment effects stop once for the old item and start once for the
 *   new one (not once per attribute modifier, and also for items without modifiers); a broken item does not start
 *   them. The per-modifier calls inside 1.21.1's lambdas are suppressed while the change is collected.</li>
 *   <li>Active location effects are kept per equipment slot ({@link LocationEffects}), as the current game does.</li>
 *   <li>A breaking item stops its effects in onEquippedItemBroken, as natively.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLocationEffectsMixin extends Entity implements LocationEffects.Holder {
    @Unique
    private boolean vbp$collecting;
    @Unique
    private final EnumMap<EquipmentSlot, Map<Enchantment, Set<EnchantmentLocationBasedEffect>>> vbp$activeBySlot = new EnumMap<>(EquipmentSlot.class);

    @Shadow
    private ItemStack lastBodyItemStack;

    protected LivingEntityLocationEffectsMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    private ItemStack getLastHandItem(EquipmentSlot slot) {
        throw new AssertionError();
    }

    @Shadow
    private ItemStack getLastArmorItem(EquipmentSlot slot) {
        throw new AssertionError();
    }

    @Shadow
    public abstract ItemStack getItemBySlot(EquipmentSlot slot);

    @Shadow
    @Nullable
    public abstract AttributeInstance getAttribute(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute);

    @Override
    public boolean vbp$collectingEquipment() {
        return this.vbp$collecting;
    }

    @Override
    public Map<Enchantment, Set<EnchantmentLocationBasedEffect>> vbp$activeLocationEffects(EquipmentSlot slot) {
        return this.vbp$activeBySlot.computeIfAbsent(slot, s -> new Reference2ObjectArrayMap<>());
    }

    @Inject(method = "collectEquipmentChanges", at = @At("HEAD"))
    private void vbp$startCollecting(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Map<EquipmentSlot, ItemStack>> cir) {
        this.vbp$collecting = ParityConfig.NATIVE_EQUIP_LOCATION_EFFECTS.get();
    }

    @ModifyReturnValue(method = "collectEquipmentChanges", at = @At("RETURN"))
    private Map<EquipmentSlot, ItemStack> vbp$oncePerItem(@Nullable Map<EquipmentSlot, ItemStack> changes) {
        boolean wasCollecting = this.vbp$collecting;
        this.vbp$collecting = false;
        if (!wasCollecting || changes == null) {
            return changes;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        for (EquipmentSlot slot : changes.keySet()) {
            // if/else instead of an enum switch: javac would emit a synthetic $1 switch-map class, which Mixin 0.15 cannot load
            EquipmentSlot.Type slotType = slot.getType();
            ItemStack previous;
            if (slotType == EquipmentSlot.Type.HAND) {
                previous = this.getLastHandItem(slot);
            } else if (slotType == EquipmentSlot.Type.HUMANOID_ARMOR) {
                previous = this.getLastArmorItem(slot);
            } else {
                previous = this.lastBodyItemStack;
            }
            if (!previous.isEmpty()) {
                EnchantmentHelper.stopLocationBasedEffects(previous, self, slot);
            }
        }
        if (this.level() instanceof ServerLevel level) {
            for (Map.Entry<EquipmentSlot, ItemStack> entry : changes.entrySet()) {
                ItemStack current = entry.getValue();
                if (!current.isEmpty() && !(current.isDamageableItem() && current.getDamageValue() >= current.getMaxDamage())) {
                    EnchantmentHelper.runLocationChangedEffects(level, current, self, entry.getKey());
                }
            }
        }
        return changes;
    }

    @Inject(method = "onEquippedItemBroken", at = @At("TAIL"))
    private void vbp$stopOnBreak(Item item, EquipmentSlot slot, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_EQUIP_LOCATION_EFFECTS.get()) {
            return;
        }
        ItemStack stack = this.getItemBySlot(slot);
        stack.forEachModifier(slot, (attribute, modifier) -> {
            AttributeInstance instance = this.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(modifier);
            }
        });
        EnchantmentHelper.stopLocationBasedEffects(stack, (LivingEntity) (Object) this, slot);
    }
}
