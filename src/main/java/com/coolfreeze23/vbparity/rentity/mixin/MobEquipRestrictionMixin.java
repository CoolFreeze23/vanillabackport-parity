package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.misc.mixin.AbstractHorseInventoryAccessor;
import com.coolfreeze23.vbparity.rentity.NativeEquipRestriction;
import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * <ul>
 * <li>RES-ENT-M04: native Mob.equipItemIfPossible returns EMPTY, before any drop roll, when the item's equippable does
 * not allow the mob (a zombie no longer takes saddles, horse or wolf armor, carpets, harnesses or nautilus armor).</li>
 * <li>RES-ENT-M02: the horse family's saddle is native SADDLE-slot equipment, dropped by dropCustomDeathLoot (so only
 * with doMobLoot), after the other slots, with a guaranteed nextFloat() &lt; 2.0 roll. AbstractHorseSaddleDropMixin keeps
 * dropEquipment from also dropping it.</li>
 * </ul>
 */
@Mixin(Mob.class)
public abstract class MobEquipRestrictionMixin {
    @Inject(method = "equipItemIfPossible(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeEquippableGate(ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        if (REntity.on(ParityConfig.NATIVE_MOB_ITEM_PICKUP) && NativeEquipRestriction.restricted(stack, (Mob) (Object) this)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }

    @Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
    private void vbp$horseSaddleSlot(ServerLevel level, DamageSource source, boolean recentlyHit, CallbackInfo ci) {
        if ((Object) this instanceof AbstractHorse horse && REntity.on(ParityConfig.NATIVE_SADDLE_DROP)) {
            SimpleContainer inventory = ((AbstractHorseInventoryAccessor) horse).vbp$inventory();
            if (inventory == null || inventory.getContainerSize() == 0) {
                return;
            }
            ItemStack saddle = inventory.getItem(0);
            if (saddle.is(Items.SADDLE) && !EnchantmentHelper.has(saddle, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)
                && horse.getRandom().nextFloat() < 2.0F) {
                horse.spawnAtLocation(saddle);
                inventory.setItem(0, ItemStack.EMPTY);
            }
        }
    }
}
