package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.coolfreeze23.vbparity.systems.component.NativeGlide;
import com.coolfreeze23.vbparity.systems.component.NativeUse;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DeathProtection;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Native 26.2 death_protection, equippable slot/sound and consumable use effects on living entities. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityComponentsMixin {
    /** A native consumable emits its own particles and sounds (onUseTick, and 16 on consume). */
    @Inject(method = "triggerItemUseEffects", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeConsumableEffects(ItemStack stack, int amount, CallbackInfo ci) {
        if (NativeUse.consumable(stack) != null) {
            ci.cancel();
        }
    }

    /**
     * Native {@code checkTotemDeathProtection}: the first hand item with {@code death_protection} saves the entity and
     * runs its death effects. The 1.21.1 totem counts as having the totem's native value. NeoForge's totem event still fires.
     */
    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeDeathProtection(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (!NativeComponents.on() || NativeComponents.active(NativeComponents.DEATH_PROTECTION) == null) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            cir.setReturnValue(false);
            return;
        }
        ItemStack protectionItem = null;
        DeathProtection protection = null;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = self.getItemInHand(hand);
            protection = protectionOf(stack);
            if (protection != null && CommonHooks.onLivingUseTotem(self, source, stack, hand)) {
                protectionItem = stack.copy();
                stack.shrink(1);
                break;
            }
            protection = null;
        }
        if (protectionItem != null) {
            if (self instanceof ServerPlayer player) {
                player.awardStat(Stats.ITEM_USED.get(protectionItem.getItem()));
                CriteriaTriggers.USED_TOTEM.trigger(player, protectionItem);
                self.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
            }
            self.setHealth(1.0F);
            protection.applyEffects(protectionItem, self);
            self.level().broadcastEntityEvent(self, (byte) 35);
        }
        cir.setReturnValue(protectionItem != null);
    }

    /** The totem of undying gets its native value as a default component (NativeDefaults), so this is {@code stack.get}. */
    private static DeathProtection protectionOf(ItemStack stack) {
        return stack.get(NativeComponents.DEATH_PROTECTION);
    }

    @WrapOperation(method = {"onEquipItem", "getEquipmentSlotForItem"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Equipable;get(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/Equipable;"))
    private Equipable vbp$nativeEquippable(ItemStack stack, Operation<Equipable> original) {
        Equipable adapter = NativeEquip.equipable(stack);
        return adapter != null ? adapter : original.call(stack);
    }

    @WrapOperation(method = "updateFallFlying",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean vbp$nativeGlider(ItemStack chest, LivingEntity entity, Operation<Boolean> original) {
        if (original.call(chest, entity) && NativeGlide.elytraAllowed(chest)) {
            return true;
        }
        return NativeGlide.canGlide(entity);
    }

    @WrapOperation(method = "updateFallFlying",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;elytraFlightTick(Lnet/minecraft/world/entity/LivingEntity;I)Z"))
    private boolean vbp$nativeGliderTick(ItemStack chest, LivingEntity entity, int ticks, Operation<Boolean> original) {
        if (chest.canElytraFly(entity) && NativeGlide.elytraAllowed(chest)) {
            return original.call(chest, entity, ticks);
        }
        NativeGlide.tick(entity, ticks);
        return true;
    }
}
