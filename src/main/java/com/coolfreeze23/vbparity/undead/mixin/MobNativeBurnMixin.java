package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-Z13 / HOS-C06 / HOS-Z10: native Mob.aiStep runs burnUndead() right after LivingEntity.aiStep for every
 * #burn_in_daylight mob: alive check, sun roll, then the sun-protection slot (HEAD; BODY for the zombie horse and
 * zombie nautilus) wears by nextInt(2), or the mob is set on fire for 8 seconds. In 1.21.1 zombies, skeletons and
 * phantoms burn themselves before their movement (skeletons even while dying, phantoms ignoring a head item, zombified
 * piglins too); those paths are switched off by the class mixins of this package.
 * AI-MNT-06: the one burnUndead hook, also for the zombie horse (always; it is VanillaBackport content), which burns
 * here before the horse's own heal and eat-grass rolls and protects itself with its BODY slot.
 */
@Mixin(Mob.class)
public abstract class MobNativeBurnMixin extends LivingEntity {
    protected MobNativeBurnMixin(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Shadow
    protected abstract boolean isSunBurnTick();

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;aiStep()V", shift = At.Shift.AFTER))
    private void vbp$burnUndead(CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        // The zombie horse burns natively whatever native_sun_burn says: its burning is VanillaBackport content (AI-MNT-06).
        if (!(self instanceof ZombieHorse) && !UndeadParity.burnsByTag(self)) {
            return;
        }
        if (this.isAlive() && this.isSunBurnTick()) {
            EquipmentSlot slot = UndeadParity.sunProtectionSlot(self);
            ItemStack blocker = this.getItemBySlot(slot);
            if (!blocker.isEmpty()) {
                if (blocker.isDamageableItem()) {
                    Item item = blocker.getItem();
                    blocker.setDamageValue(blocker.getDamageValue() + this.random.nextInt(2));
                    if (blocker.getDamageValue() >= blocker.getMaxDamage()) {
                        this.onEquippedItemBroken(item, slot);
                        this.setItemSlot(slot, ItemStack.EMPTY);
                    }
                }
            } else {
                this.igniteForSeconds(8.0F);
            }
        }
    }
}
