package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.advancements.critereon.ConsumeItemTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.world.item.HoneyBottleItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-UI16: a honey bottle counts once in "times used" and fires consume_item once (Player.eat already does both; 1.21.1's
 * HoneyBottleItem did them a second time).
 */
@Mixin(HoneyBottleItem.class)
public abstract class HoneyBottleItemMixin {
    @WrapWithCondition(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/advancements/critereon/ConsumeItemTrigger;trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;)V"))
    private boolean vbp$noSecondTrigger(ConsumeItemTrigger trigger, ServerPlayer player, ItemStack stack) {
        return !ParityConfig.NATIVE_PLAYER_FIXES.get();
    }

    @WrapWithCondition(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;awardStat(Lnet/minecraft/stats/Stat;)V"))
    private boolean vbp$noSecondStat(ServerPlayer player, Stat<?> stat) {
        return !ParityConfig.NATIVE_PLAYER_FIXES.get();
    }
}
