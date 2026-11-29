package com.coolfreeze23.vbparity.etrade.trade;

import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/**
 * The 26.2 loot functions the wandering trader data uses that 1.21.1 lacks or has in an older shape:
 * {@code enchant_with_levels} with {@code include_additional_cost_component}, {@code filtered} with
 * {@code on_pass}/{@code on_fail}, and {@code discard}. Registered as {@code vbparity:*}; the shipped trade data uses
 * those names.
 */
public final class TradeFunctions {
    /** Native {@code LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED}. */
    public static final LootContextParam<Unit> ADDITIONAL_COST_COMPONENT_ALLOWED =
        new LootContextParam<>(ResourceLocation.fromNamespaceAndPath("vbparity", "additional_cost_component_allowed"));
    /** Native {@code LootContextParamSets.VILLAGER_TRADE}: origin and this_entity required, additional cost allowed optional. */
    public static final LootContextParamSet VILLAGER_TRADE = LootContextParamSet.builder()
        .required(LootContextParams.ORIGIN).required(LootContextParams.THIS_ENTITY).optional(ADDITIONAL_COST_COMPONENT_ALLOWED).build();

    public static final LootItemFunctionType<EnchantWithLevels> ENCHANT_WITH_LEVELS = new LootItemFunctionType<>(EnchantWithLevels.CODEC);
    public static final LootItemFunctionType<Filtered> FILTERED = new LootItemFunctionType<>(Filtered.CODEC);
    public static final LootItemFunctionType<Discard> DISCARD = new LootItemFunctionType<>(Discard.CODEC);

    private TradeFunctions() {
    }

    public static void register(BiConsumer<ResourceLocation, LootItemFunctionType<?>> helper) {
        helper.accept(ResourceLocation.fromNamespaceAndPath("vbparity", "enchant_with_levels"), ENCHANT_WITH_LEVELS);
        helper.accept(ResourceLocation.fromNamespaceAndPath("vbparity", "filtered"), FILTERED);
        helper.accept(ResourceLocation.fromNamespaceAndPath("vbparity", "discard"), DISCARD);
    }

    /** Native EnchantWithLevelsFunction.run: same draws as 1.21.1's, plus the additional trade cost component. */
    public static final class EnchantWithLevels extends LootItemConditionalFunction {
        public static final MapCodec<EnchantWithLevels> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(
                NumberProviders.CODEC.fieldOf("levels").forGetter(f -> f.levels),
                RegistryCodecs.homogeneousList(Registries.ENCHANTMENT).optionalFieldOf("options").forGetter(f -> f.options),
                Codec.BOOL.optionalFieldOf("include_additional_cost_component", false).forGetter(f -> f.includeAdditionalCostComponent)))
            .apply(i, EnchantWithLevels::new));

        private final NumberProvider levels;
        private final Optional<HolderSet<Enchantment>> options;
        private final boolean includeAdditionalCostComponent;

        private EnchantWithLevels(List<LootItemCondition> predicates, NumberProvider levels, Optional<HolderSet<Enchantment>> options,
                                  boolean includeAdditionalCostComponent) {
            super(predicates);
            this.levels = levels;
            this.options = options;
            this.includeAdditionalCostComponent = includeAdditionalCostComponent;
        }

        @Override
        public LootItemFunctionType<EnchantWithLevels> getType() {
            return ENCHANT_WITH_LEVELS;
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            RandomSource random = context.getRandom();
            RegistryAccess registryAccess = context.getLevel().registryAccess();
            int enchantmentCost = this.levels.getInt(context);
            ItemStack result = EnchantmentHelper.enchantItem(random, stack, enchantmentCost, registryAccess, this.options);
            if (this.includeAdditionalCostComponent && context.hasParam(ADDITIONAL_COST_COMPONENT_ALLOWED) && !result.isEmpty()
                && enchantmentCost > 0) {
                result.set(ETradeRegistry.ADDITIONAL_TRADE_COST, enchantmentCost);
            }
            return result;
        }
    }

    /** Native FilteredFunction: on_pass when the item matches, else on_fail (either optional). */
    public static final class Filtered extends LootItemConditionalFunction {
        public static final MapCodec<Filtered> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(
                ItemPredicate.CODEC.fieldOf("item_filter").forGetter(f -> f.filter),
                LootItemFunctions.ROOT_CODEC.optionalFieldOf("on_pass").forGetter(f -> f.onPass),
                LootItemFunctions.ROOT_CODEC.optionalFieldOf("on_fail").forGetter(f -> f.onFail)))
            .apply(i, Filtered::new));

        private final ItemPredicate filter;
        private final Optional<LootItemFunction> onPass;
        private final Optional<LootItemFunction> onFail;

        private Filtered(List<LootItemCondition> predicates, ItemPredicate filter, Optional<LootItemFunction> onPass,
                         Optional<LootItemFunction> onFail) {
            super(predicates);
            this.filter = filter;
            this.onPass = onPass;
            this.onFail = onFail;
        }

        @Override
        public LootItemFunctionType<Filtered> getType() {
            return FILTERED;
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            Optional<LootItemFunction> function = this.filter.test(stack) ? this.onPass : this.onFail;
            return function.isPresent() ? function.get().apply(stack, context) : stack;
        }
    }

    /** Native DiscardItem: always empty. */
    public static final class Discard extends LootItemConditionalFunction {
        public static final MapCodec<Discard> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, Discard::new));

        private Discard(List<LootItemCondition> predicates) {
            super(predicates);
        }

        @Override
        public LootItemFunctionType<Discard> getType() {
            return DISCARD;
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            return ItemStack.EMPTY;
        }
    }
}
