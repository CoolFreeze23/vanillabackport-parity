package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.stats.Stat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.PotionItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VP-UI16: making mud with a water bottle does not count as using the potion (no awardStat in the current game's useOn). */
@Mixin(PotionItem.class)
public abstract class PotionItemMudMixin {
    @WrapWithCondition(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;awardStat(Lnet/minecraft/stats/Stat;)V"))
    private boolean vbp$noMudStat(Player player, Stat<?> stat) {
        return !ParityConfig.NATIVE_PLAYER_FIXES.get();
    }
}
