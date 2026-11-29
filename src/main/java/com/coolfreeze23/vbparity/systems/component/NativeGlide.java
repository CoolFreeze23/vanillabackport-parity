package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Native 26.2 {@code glider}: an item with {@code glider} and an {@code equippable} slot glides while worn in that slot
 * and is not about to break. The 1.21.1 elytra keeps its own code; it carries {@code glider} as a default component, and
 * an elytra whose {@code glider} was removed no longer glides, as natively.
 */
public final class NativeGlide {
    private NativeGlide() {
    }

    public static boolean active() {
        return NativeComponents.on() && NativeComponents.active(NativeComponents.GLIDER) != null;
    }

    /** False for an elytra that lost its {@code glider} component. */
    public static boolean elytraAllowed(ItemStack stack) {
        return !active() || !(stack.getItem() instanceof ElytraItem) || stack.has(NativeComponents.GLIDER);
    }

    /** Native {@code canGlideUsing} for non-elytra items. */
    public static boolean canGlideUsing(ItemStack stack, EquipmentSlot slot) {
        if (!active() || stack.getItem() instanceof ElytraItem || !stack.has(NativeComponents.GLIDER)) {
            return false;
        }
        Equippable equippable = NativeEquip.equippable(stack);
        return equippable != null && slot == equippable.equipmentSlot() && !(stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1);
    }

    public static boolean canGlide(LivingEntity entity) {
        if (entity.onGround() || entity.isPassenger() || entity.hasEffect(MobEffects.LEVITATION)) {
            return false;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (canGlideUsing(entity.getItemBySlot(slot), slot)) {
                return true;
            }
        }
        return false;
    }

    /** Native glide upkeep: every 20 ticks one random gliding item takes 1 damage; a glide game event every 10. */
    public static void tick(LivingEntity entity, int fallFlyTicks) {
        int next = fallFlyTicks + 1;
        if (!entity.level().isClientSide() && next % 10 == 0) {
            int tens = next / 10;
            if (tens % 2 == 0) {
                List<EquipmentSlot> slots = new ArrayList<>();
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (canGlideUsing(entity.getItemBySlot(slot), slot)) {
                        slots.add(slot);
                    }
                }
                if (!slots.isEmpty()) {
                    EquipmentSlot slot = Util.getRandom(slots, entity.getRandom());
                    entity.getItemBySlot(slot).hurtAndBreak(1, entity, slot);
                }
            }
            entity.gameEvent(GameEvent.ELYTRA_GLIDE);
        }
    }
}
