package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.type.CooldownGroups;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native cooldown groups: a stack whose {@code use_cooldown} names a group is checked against that group. */
@Mixin(ServerPlayerGameMode.class)
public abstract class CooldownGroupMixin {
    @WrapOperation(method = {"useItem", "useItemOn"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$cooldownGroup(ItemCooldowns cooldowns, Item item, Operation<Boolean> original,
                                      @Local(argsOnly = true) ServerPlayer player, @Local(argsOnly = true) ItemStack stack) {
        if (CooldownGroups.group(stack) != null) {
            return CooldownGroups.isOnCooldown(player, stack);
        }
        return original.call(cooldowns, item);
    }
}
