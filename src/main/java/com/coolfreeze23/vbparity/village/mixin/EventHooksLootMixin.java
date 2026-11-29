package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.village.RebalanceChestLoot;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.event.EventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** After every LootTableLoadEvent listener: the native layout of the trade_rebalance chest tables. */
@Mixin(EventHooks.class)
public abstract class EventHooksLootMixin {
    @ModifyReturnValue(method = "loadLootTable(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/world/level/storage/loot/LootTable;)Lnet/minecraft/world/level/storage/loot/LootTable;",
        at = @At("RETURN"), remap = false)
    private static LootTable vbp$nativeRebalanceChests(LootTable table, @Local(argsOnly = true) HolderLookup.Provider registries,
                                                       @Local(argsOnly = true) ResourceLocation name) {
        return RebalanceChestLoot.apply(registries, name, table);
    }
}
