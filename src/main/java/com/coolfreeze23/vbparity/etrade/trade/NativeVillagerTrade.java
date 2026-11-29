package com.coolfreeze23.vbparity.etrade.trade;

import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/**
 * Port of native {@code net.minecraft.world.item.trading.VillagerTrade} (26.2): the same JSON fields and defaults
 * (max_uses 4, reputation_discount 0, xp 1) and the same {@link #getOffer} steps and random calls.
 */
public final class NativeVillagerTrade {
    public static final Codec<NativeVillagerTrade> CODEC = RecordCodecBuilder.create(i -> i.group(
            TradeCost.CODEC.fieldOf("wants").forGetter(t -> t.wants),
            TradeCost.CODEC.optionalFieldOf("additional_wants").forGetter(t -> t.additionalWants),
            ItemStack.CODEC.fieldOf("gives").forGetter(t -> t.gives),
            NumberProviders.CODEC.optionalFieldOf("max_uses", ConstantValue.exactly(4.0F)).forGetter(t -> t.maxUses),
            NumberProviders.CODEC.optionalFieldOf("reputation_discount", ConstantValue.exactly(0.0F)).forGetter(t -> t.reputationDiscount),
            NumberProviders.CODEC.optionalFieldOf("xp", ConstantValue.exactly(1.0F)).forGetter(t -> t.xp),
            LootItemCondition.DIRECT_CODEC.optionalFieldOf("merchant_predicate").forGetter(t -> t.merchantPredicate),
            LootItemFunctions.ROOT_CODEC.listOf().optionalFieldOf("given_item_modifiers", List.of()).forGetter(t -> t.givenItemModifiers),
            RegistryCodecs.homogeneousList(Registries.ENCHANTMENT).optionalFieldOf("double_trade_price_enchantments")
                .forGetter(t -> t.doubleTradePriceEnchantments))
        .apply(i, NativeVillagerTrade::new));

    private final TradeCost wants;
    private final Optional<TradeCost> additionalWants;
    private final ItemStack gives;
    private final NumberProvider maxUses;
    private final NumberProvider reputationDiscount;
    private final NumberProvider xp;
    private final Optional<LootItemCondition> merchantPredicate;
    private final List<LootItemFunction> givenItemModifiers;
    private final Optional<HolderSet<Enchantment>> doubleTradePriceEnchantments;

    private NativeVillagerTrade(TradeCost wants, Optional<TradeCost> additionalWants, ItemStack gives, NumberProvider maxUses,
                                NumberProvider reputationDiscount, NumberProvider xp, Optional<LootItemCondition> merchantPredicate,
                                List<LootItemFunction> givenItemModifiers, Optional<HolderSet<Enchantment>> doubleTradePriceEnchantments) {
        this.wants = wants;
        this.additionalWants = additionalWants;
        this.gives = gives;
        this.maxUses = maxUses;
        this.reputationDiscount = reputationDiscount;
        this.xp = xp;
        this.merchantPredicate = merchantPredicate;
        this.givenItemModifiers = givenItemModifiers;
        this.doubleTradePriceEnchantments = doubleTradePriceEnchantments;
    }

    public ItemStack gives() {
        return this.gives;
    }

    public TradeCost wants() {
        return this.wants;
    }

    @Nullable
    public MerchantOffer getOffer(LootContext lootContext) {
        if (this.merchantPredicate.isPresent() && !this.merchantPredicate.get().test(lootContext)) {
            return null;
        }
        ItemStack result = this.gives.copy();
        int additionalCost = 0;
        for (LootItemFunction modifier : this.givenItemModifiers) {
            result = modifier.apply(result, lootContext);
            if (result.isEmpty()) {
                return null;
            }
        }
        Integer additionalTradeCost = result.remove(ETradeRegistry.ADDITIONAL_TRADE_COST);
        if (additionalTradeCost != null) {
            additionalCost += additionalTradeCost;
        }
        if (this.doubleTradePriceEnchantments.isPresent()) {
            HolderSet<Enchantment> enchantments = this.doubleTradePriceEnchantments.get();
            ItemEnchantments stored = result.get(DataComponents.STORED_ENCHANTMENTS);
            if (stored != null && stored.keySet().stream().anyMatch(enchantments::contains)) {
                additionalCost *= 2;
            }
        }
        ItemCost itemCost = this.wants.toItemCost(lootContext, additionalCost);
        if (itemCost.count() < 1) {
            return null;
        }
        Optional<ItemCost> additionalItemCost = this.additionalWants.map(cost -> cost.toItemCost(lootContext, 0));
        if (additionalItemCost.isPresent() && additionalItemCost.get().count() < 1) {
            return null;
        }
        return new MerchantOffer(itemCost, additionalItemCost, result,
            Math.max(this.maxUses.getInt(lootContext), 1),
            Math.max(this.xp.getInt(lootContext), 0),
            Math.max(this.reputationDiscount.getFloat(lootContext), 0.0F));
    }
}
