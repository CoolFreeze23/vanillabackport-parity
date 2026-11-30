package com.coolfreeze23.vbparity.rentity;

import com.blackgear.vanillabackport.common.level.items.HarnessItem;
import com.blackgear.vanillabackport.common.level.items.NautilusArmorItem;
import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.WoolCarpetBlock;

/**
 * RES-ENT-M04: native LivingEntity.isEquippableInSlot for the slot getEquipmentSlotForItem picks. A mob may only take
 * an item whose equippable allows its type: saddles (#can_equip_saddle), horse armor (#can_wear_horse_armor), wolf armor
 * (wolf), wool carpets (llama, trader llama), harnesses (happy ghast) and nautilus armor (nautilus, zombie nautilus).
 * Items without an equippable go to the main hand, as in 1.21.1.
 */
public final class NativeEquipRestriction {
    private static final TagKey<EntityType<?>> CAN_EQUIP_SADDLE = tag("can_equip_saddle");
    private static final TagKey<EntityType<?>> CAN_WEAR_HORSE_ARMOR = tag("can_wear_horse_armor");
    private static final TagKey<EntityType<?>> CAN_EQUIP_HARNESS = tag("can_equip_harness");
    private static final TagKey<EntityType<?>> CAN_WEAR_NAUTILUS_ARMOR = tag("can_wear_nautilus_armor");

    private NativeEquipRestriction() {
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace(name));
    }

    /** True when the current game would refuse to equip this stack on this entity. */
    public static boolean restricted(ItemStack stack, LivingEntity entity) {
        EntityType<?> type = entity.getType();
        // VB items first: the native-components view of nautilus armor is an unrestricted armor item
        if (stack.getItem() instanceof HarnessItem) {
            return !type.is(CAN_EQUIP_HARNESS) && type != ModEntityTypes.HAPPY_GHAST.get();
        }
        if (stack.getItem() instanceof NautilusArmorItem) {
            return !type.is(CAN_WEAR_NAUTILUS_ARMOR) && type != ModEntityTypes.NAUTILUS.get() && type != ModEntityTypes.ZOMBIE_NAUTILUS.get();
        }
        Equippable equippable = NativeEquip.equippable(stack);
        if (equippable != null) {
            return !equippable.canBeEquippedBy(type);
        }
        if (stack.is(Items.SADDLE)) {
            return !type.is(CAN_EQUIP_SADDLE);
        }
        if (stack.getItem() instanceof AnimalArmorItem armor) {
            return armor.getBodyType() == AnimalArmorItem.BodyType.CANINE ? type != EntityType.WOLF
                : !type.is(CAN_WEAR_HORSE_ARMOR) && type != EntityType.HORSE && type != EntityType.ZOMBIE_HORSE;
        }
        if (stack.getItem() instanceof BlockItem block && block.getBlock() instanceof WoolCarpetBlock) {
            return type != EntityType.LLAMA && type != EntityType.TRADER_LLAMA;
        }
        return false;
    }
}
