package com.coolfreeze23.vbparity.etrade.trade;

import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/** Port of native {@code net.minecraft.world.item.trading.TradeSet} (26.2). */
public record NativeTradeSet(HolderSet<NativeVillagerTrade> trades, NumberProvider amount, boolean allowDuplicates,
                             Optional<ResourceLocation> randomSequence) {
    public static final Codec<NativeTradeSet> CODEC = RecordCodecBuilder.create(i -> i.group(
            RegistryCodecs.homogeneousList(ETradeRegistry.VILLAGER_TRADE).fieldOf("trades").forGetter(NativeTradeSet::trades),
            NumberProviders.CODEC.fieldOf("amount").forGetter(NativeTradeSet::amount),
            Codec.BOOL.optionalFieldOf("allow_duplicates", false).forGetter(NativeTradeSet::allowDuplicates),
            ResourceLocation.CODEC.optionalFieldOf("random_sequence").forGetter(NativeTradeSet::randomSequence))
        .apply(i, NativeTradeSet::new));

    public int calculateNumberOfTrades(LootContext lootContext) {
        return this.amount.getInt(lootContext);
    }
}
