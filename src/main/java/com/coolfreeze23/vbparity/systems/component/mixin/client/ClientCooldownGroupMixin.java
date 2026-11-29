package com.coolfreeze23.vbparity.systems.component.mixin.client;

import com.coolfreeze23.vbparity.systems.component.type.CooldownGroups;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Client prediction of item use honours native cooldown groups (the server refuses grouped uses that are on cooldown). */
@Mixin(MultiPlayerGameMode.class)
public abstract class ClientCooldownGroupMixin {
    @WrapOperation(method = "performUseItemOn",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$groupOn(ItemCooldowns cooldowns, Item item, Operation<Boolean> original,
                                @Local(argsOnly = true) LocalPlayer player, @Local(argsOnly = true) InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return CooldownGroups.group(stack) != null ? CooldownGroups.isOnCooldown(player, stack) : original.call(cooldowns, item);
    }

    @WrapOperation(method = "lambda$useItem$5",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$groupUse(ItemCooldowns cooldowns, Item item, Operation<Boolean> original,
                                 @Local(argsOnly = true) Player player, @Local(argsOnly = true) InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        return CooldownGroups.group(stack) != null ? CooldownGroups.isOnCooldown(player, stack) : original.call(cooldowns, item);
    }
}
