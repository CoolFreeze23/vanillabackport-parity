package com.coolfreeze23.vbparity.engine;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.AbstractNautilus;
import com.blackgear.vanillabackport.core.data.tags.ModItemTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * ENG-D02: native {@code LivingEntity.onEquipItem} gives EQUIP for any stack with an {@code equippable} component (saddles
 * and harnesses included, whatever the slot), and the saddle is a real equipment slot, so putting a saddle into a mount's
 * saddle slot or taking it out (inventory screen, dispenser, shears) emits EQUIP / UNEQUIP from the mount.
 */
public final class EquipEvents {
    private EquipEvents() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_EQUIP_EVENTS);
    }

    /** True for a stack that has the native equippable component (1.21.1 Equipable only covers armour-like items). */
    public static boolean nativeEquippable(ItemStack stack) {
        return !stack.isEmpty() && (NativeEquip.equippable(stack) != null || stack.is(Items.SADDLE) || stack.is(ModItemTags.HARNESSES));
    }

    /** Mounts whose saddle lives in an inventory slot: their containerChanged emits the saddle events. */
    public static boolean inventorySaddle(Entity entity) {
        return entity instanceof AbstractHorse || entity instanceof AbstractNautilus;
    }

    /** The native onEquipItem game event for a saddle-slot change (server side, not on the first tick). */
    public static void saddleSlotChanged(LivingEntity mount, ItemStack before, ItemStack after) {
        if (!on() || mount.level().isClientSide() || mount.isSpectator() || ((com.coolfreeze23.vbparity.engine.mixin.EntityFirstTickAccessor) mount).vbp$firstTick() || ItemStack.isSameItemSameComponents(before, after)) {
            return;
        }
        mount.gameEvent(nativeEquippable(after) ? GameEvent.EQUIP : GameEvent.UNEQUIP);
    }
}
