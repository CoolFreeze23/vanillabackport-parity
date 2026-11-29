package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Native 26.2 {@code equippable} on 1.21.1's equipment paths (slot choice, equip sound, dispensers). */
public final class NativeEquip {
    /** Native {@code EquipmentDispenseItemBehavior}. */
    public static final DispenseItemBehavior DISPENSE = new DefaultDispenseItemBehavior() {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack dispensed) {
            return dispenseEquipment(source, dispensed) ? dispensed : super.execute(source, dispensed);
        }
    };

    private NativeEquip() {
    }

    @Nullable
    public static Equippable equippable(ItemStack stack) {
        return NativeComponents.get(stack, NativeComponents.EQUIPPABLE);
    }

    /** A 1.21.1 {@link Equipable} view of the stack's {@code equippable}, or null. */
    @Nullable
    public static Equipable equipable(ItemStack stack) {
        Equippable equippable = equippable(stack);
        if (equippable == null || equippable.equipmentSlot() == null) {
            return null;
        }
        EquipmentSlot slot = equippable.equipmentSlot();
        Holder<SoundEvent> sound = equippable.equipSound();
        return new Equipable() {
            @Override
            public EquipmentSlot getEquipmentSlot() {
                return slot;
            }

            @Override
            public Holder<SoundEvent> getEquipSound() {
                return sound;
            }
        };
    }

    /** Native {@code LivingEntity.canEquipWithDispenser}; 1.21.1's {@code canTakeItem} stands in for {@code canDispenserEquipIntoSlot}. */
    public static boolean canEquipWithDispenser(LivingEntity entity, ItemStack stack) {
        if (!entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        Equippable equippable = equippable(stack);
        if (equippable == null || !equippable.dispensable() || equippable.equipmentSlot() == null) {
            return false;
        }
        EquipmentSlot slot = equippable.equipmentSlot();
        return entity.canUseSlot(slot) && equippable.canBeEquippedBy(entity.getType())
            && entity.getItemBySlot(slot).isEmpty() && canDispenserEquipIntoSlot(entity, slot);
    }

    /** Native {@code canDispenserEquipIntoSlot} and its overrides. */
    private static boolean canDispenserEquipIntoSlot(LivingEntity entity, EquipmentSlot slot) {
        if (entity instanceof net.minecraft.world.entity.animal.allay.Allay) {
            return false;
        }
        if (entity instanceof net.minecraft.world.entity.animal.Dolphin || entity instanceof net.minecraft.world.entity.animal.Fox) {
            return slot == EquipmentSlot.MAINHAND && ((Mob) entity).canPickUpLoot();
        }
        if (entity instanceof net.minecraft.world.entity.animal.horse.AbstractHorse horse) {
            return slot == EquipmentSlot.BODY && horse.isTamed() || horse.canPickUpLoot();
        }
        if (entity instanceof Mob mob) {
            return mob.canPickUpLoot();
        }
        return true;
    }

    public static boolean dispenseEquipment(BlockSource source, ItemStack dispensed) {
        BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        var entities = source.level().getEntitiesOfClass(LivingEntity.class, new AABB(pos), e -> canEquipWithDispenser(e, dispensed));
        if (entities.isEmpty()) {
            return false;
        }
        LivingEntity target = entities.getFirst();
        EquipmentSlot slot = target.getEquipmentSlotForItem(dispensed);
        ItemStack equip = dispensed.split(1);
        target.setItemSlot(slot, equip);
        if (target instanceof Mob mob) {
            mob.setGuaranteedDrop(slot);
            mob.setPersistenceRequired();
        }
        return true;
    }
}
