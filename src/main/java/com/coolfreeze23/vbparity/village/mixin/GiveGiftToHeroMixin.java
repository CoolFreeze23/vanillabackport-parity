package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.village.VillageData;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.GiveGiftToHero;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-VB-10: native babies throw the {@code baby_gift} table and villagers without a profession gift the
 * {@code unemployed_gift} table (1.21.1: a hard-coded poppy and wheat seeds). Profession gifts already come from
 * NeoForge's raid_hero_gifts data map.
 */
@Mixin(GiveGiftToHero.class)
public abstract class GiveGiftToHeroMixin {
    @ModifyReturnValue(method = "getItemToThrow", at = @At("RETURN"))
    private List<ItemStack> vbp$giftTables(List<ItemStack> original, @Local(argsOnly = true) Villager villager) {
        if (!ParityConfig.NATIVE_VILLAGER_DATA.get() || !(villager.level() instanceof ServerLevel level)) {
            return original;
        }
        ResourceKey<LootTable> table;
        if (villager.isBaby()) {
            table = VillageData.BABY_VILLAGER_GIFT;
        } else if (vbp$noProfessionGift(villager)) {
            table = VillageData.UNEMPLOYED_GIFT;
        } else {
            return original;
        }
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, villager.position())
            .withParameter(LootContextParams.THIS_ENTITY, villager)
            .create(LootContextParamSets.GIFT);
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params);
    }

    private static boolean vbp$noProfessionGift(Villager villager) {
        return net.minecraft.core.registries.BuiltInRegistries.VILLAGER_PROFESSION.wrapAsHolder(villager.getVillagerData().getProfession())
            .getData(net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps.RAID_HERO_GIFTS) == null;
    }
}
