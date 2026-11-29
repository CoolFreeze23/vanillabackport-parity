package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.etrade.ETradeRegistry;
import com.coolfreeze23.vbparity.etrade.trade.TradeFunctions;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.Util;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.LootNumberProviderType;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;
import org.slf4j.Logger;

/**
 * PAS-VT-07: the 26.2 loot pieces the villager trade data uses that 1.21.1 lacks or has in an older shape
 * ({@code enchant_randomly} with {@code include_additional_cost_component}, {@code set_random_dyes},
 * {@code set_random_potion}, the {@code sum} number provider, the {@code map_id} and {@code dyed_color} item
 * sub-predicates). Line ports of the native classes, registered under {@code vbparity:}.
 */
public final class VillageFunctions {
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final LootItemFunctionType<EnchantRandomly> ENCHANT_RANDOMLY = new LootItemFunctionType<>(EnchantRandomly.CODEC);
    public static final LootItemFunctionType<SetRandomDyes> SET_RANDOM_DYES = new LootItemFunctionType<>(SetRandomDyes.CODEC);
    public static final LootItemFunctionType<SetRandomPotion> SET_RANDOM_POTION = new LootItemFunctionType<>(SetRandomPotion.CODEC);
    public static final LootNumberProviderType SUM = new LootNumberProviderType(Sum.CODEC);
    public static final ItemSubPredicate.Type<MapIdPredicate> MAP_ID = new ItemSubPredicate.Type<>(MapIdPredicate.CODEC);
    public static final ItemSubPredicate.Type<DyedColorPredicate> DYED_COLOR = new ItemSubPredicate.Type<>(DyedColorPredicate.CODEC);

    private VillageFunctions() {
    }

    /** Native EnchantRandomlyFunction (26.2): the 1.21.1 draws plus the additional trade cost component. */
    public static final class EnchantRandomly extends LootItemConditionalFunction {
        public static final MapCodec<EnchantRandomly> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(
                RegistryCodecs.homogeneousList(Registries.ENCHANTMENT).optionalFieldOf("options").forGetter(f -> f.options),
                Codec.BOOL.optionalFieldOf("only_compatible", true).forGetter(f -> f.onlyCompatible),
                Codec.BOOL.optionalFieldOf("include_additional_cost_component", false).forGetter(f -> f.includeAdditionalCostComponent)))
            .apply(i, EnchantRandomly::new));

        private final Optional<HolderSet<Enchantment>> options;
        private final boolean onlyCompatible;
        private final boolean includeAdditionalCostComponent;

        private EnchantRandomly(List<LootItemCondition> predicates, Optional<HolderSet<Enchantment>> options, boolean onlyCompatible,
                                boolean includeAdditionalCostComponent) {
            super(predicates);
            this.options = options;
            this.onlyCompatible = onlyCompatible;
            this.includeAdditionalCostComponent = includeAdditionalCostComponent;
        }

        @Override
        public LootItemFunctionType<EnchantRandomly> getType() {
            return ENCHANT_RANDOMLY;
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            RandomSource random = context.getRandom();
            boolean book = stack.is(Items.BOOK);
            boolean checkCompatibility = !book && this.onlyCompatible;
            Stream<Holder<Enchantment>> stream = this.options.map(HolderSet::stream)
                .orElseGet(() -> context.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).holders().map(Function.identity()))
                .filter(e -> !checkCompatibility || stack.supportsEnchantment(e));
            List<Holder<Enchantment>> list = stream.toList();
            Optional<Holder<Enchantment>> enchantment = Util.getRandomSafe(list, random);
            if (enchantment.isEmpty()) {
                LOGGER.warn("Couldn't find a compatible enchantment for {}", stack);
                return stack;
            }
            return this.enchantItem(stack, enchantment.get(), context);
        }

        private ItemStack enchantItem(ItemStack stack, Holder<Enchantment> enchantment, LootContext context) {
            RandomSource random = context.getRandom();
            int level = Mth.nextInt(random, enchantment.value().getMinLevel(), enchantment.value().getMaxLevel());
            if (stack.is(Items.BOOK)) {
                stack = new ItemStack(Items.ENCHANTED_BOOK);
            }
            stack.enchant(enchantment, level);
            if (this.includeAdditionalCostComponent && context.hasParam(TradeFunctions.ADDITIONAL_COST_COMPONENT_ALLOWED)) {
                stack.set(ETradeRegistry.ADDITIONAL_TRADE_COST, 2 + random.nextInt(5 + level * 10) + 3 * level);
            }
            return stack;
        }
    }

    /** Native SetRandomDyesFunction: number_of_dyes uniform dye colours mixed with the native formula. */
    public static final class SetRandomDyes extends LootItemConditionalFunction {
        public static final MapCodec<SetRandomDyes> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(NumberProviders.CODEC.fieldOf("number_of_dyes").forGetter(f -> f.numberOfDyes))
            .apply(i, SetRandomDyes::new));

        private final NumberProvider numberOfDyes;

        private SetRandomDyes(List<LootItemCondition> predicates, NumberProvider numberOfDyes) {
            super(predicates);
            this.numberOfDyes = numberOfDyes;
        }

        @Override
        public LootItemFunctionType<SetRandomDyes> getType() {
            return SET_RANDOM_DYES;
        }

        @Override
        public Set<LootContextParam<?>> getReferencedContextParams() {
            return this.numberOfDyes.getReferencedContextParams();
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            RandomSource random = context.getRandom();
            int rolls = this.numberOfDyes.getInt(context);
            if (rolls <= 0) {
                return stack;
            }
            List<DyeColor> dyes = new ArrayList<>(rolls);
            for (int i = 0; i < rolls; i++) {
                dyes.add(Util.getRandom(DyeColor.values(), random));
            }
            return applyDyes(stack, dyes);
        }

        /** Native {@code DyedItemColor.applyDyes(ItemStack, List<DyeColor>)} (no dyeable check, as natively). */
        public static ItemStack applyDyes(ItemStack stack, List<DyeColor> dyes) {
            DyedItemColor current = stack.get(DataComponents.DYED_COLOR);
            int redTotal = 0;
            int greenTotal = 0;
            int blueTotal = 0;
            int intensityTotal = 0;
            int colorCount = 0;
            if (current != null) {
                int red = FastColor.ARGB32.red(current.rgb());
                int green = FastColor.ARGB32.green(current.rgb());
                int blue = FastColor.ARGB32.blue(current.rgb());
                intensityTotal += Math.max(red, Math.max(green, blue));
                redTotal += red;
                greenTotal += green;
                blueTotal += blue;
                colorCount++;
            }
            for (DyeColor dye : dyes) {
                int color = dye.getTextureDiffuseColor();
                int red = FastColor.ARGB32.red(color);
                int green = FastColor.ARGB32.green(color);
                int blue = FastColor.ARGB32.blue(color);
                intensityTotal += Math.max(red, Math.max(green, blue));
                redTotal += red;
                greenTotal += green;
                blueTotal += blue;
                colorCount++;
            }
            int red = redTotal / colorCount;
            int green = greenTotal / colorCount;
            int blue = blueTotal / colorCount;
            float averageIntensity = (float) intensityTotal / colorCount;
            float resultIntensity = Math.max(red, Math.max(green, blue));
            red = (int) (red * averageIntensity / resultIntensity);
            green = (int) (green * averageIntensity / resultIntensity);
            blue = (int) (blue * averageIntensity / resultIntensity);
            ItemStack result = stack.copyWithCount(1);
            result.set(DataComponents.DYED_COLOR, new DyedItemColor(FastColor.ARGB32.color(0, red, green, blue),
                current == null || current.showInTooltip()));
            return result;
        }
    }

    /** Native SetRandomPotionFunction. */
    public static final class SetRandomPotion extends LootItemConditionalFunction {
        public static final MapCodec<SetRandomPotion> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i)
            .and(RegistryCodecs.homogeneousList(Registries.POTION).optionalFieldOf("options").forGetter(f -> f.options))
            .apply(i, SetRandomPotion::new));

        private final Optional<HolderSet<Potion>> options;

        private SetRandomPotion(List<LootItemCondition> predicates, Optional<HolderSet<Potion>> options) {
            super(predicates);
            this.options = options;
        }

        @Override
        public LootItemFunctionType<SetRandomPotion> getType() {
            return SET_RANDOM_POTION;
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            Optional<? extends Holder<Potion>> potion = this.options.isPresent()
                ? this.options.get().getRandomElement(context.getRandom())
                : context.getLevel().registryAccess().registryOrThrow(Registries.POTION).getRandom(context.getRandom());
            if (potion.isPresent()) {
                Holder<Potion> p = potion.get();
                stack.update(DataComponents.POTION_CONTENTS, PotionContents.EMPTY, c -> c.withPotion(p));
            }
            return stack;
        }
    }

    /** Native number provider {@code sum}: getInt floors the float sum. */
    public record Sum(List<NumberProvider> summands) implements NumberProvider {
        public static final MapCodec<Sum> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                NumberProviders.CODEC.listOf().fieldOf("summands").forGetter(Sum::summands))
            .apply(i, Sum::new));

        @Override
        public int getInt(LootContext context) {
            return Mth.floor(this.getFloat(context));
        }

        @Override
        public float getFloat(LootContext context) {
            float value = 0.0F;
            for (NumberProvider provider : this.summands) {
                value += provider.getFloat(context);
            }
            return value;
        }

        @Override
        public LootNumberProviderType getType() {
            return SUM;
        }

        @Override
        public Set<LootContextParam<?>> getReferencedContextParams() {
            java.util.HashSet<LootContextParam<?>> out = new java.util.HashSet<>();
            for (NumberProvider p : this.summands) {
                out.addAll(p.getReferencedContextParams());
            }
            return out;
        }
    }

    /** Native item sub-predicate {@code map_id}: the item has a map id. */
    public record MapIdPredicate() implements ItemSubPredicate {
        public static final Codec<MapIdPredicate> CODEC = Codec.unit(new MapIdPredicate());

        @Override
        public boolean matches(ItemStack stack) {
            return stack.has(DataComponents.MAP_ID);
        }
    }

    /** Native item sub-predicate {@code dyed_color}: the item has a dyed colour (the given one, if a colour is given). */
    public record DyedColorPredicate(Optional<Integer> color) implements ItemSubPredicate {
        public static final Codec<DyedColorPredicate> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("color").forGetter(DyedColorPredicate::color))
            .apply(i, DyedColorPredicate::new));

        @Override
        public boolean matches(ItemStack stack) {
            DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
            return dyed != null && (this.color.isEmpty() || this.color.get() == dyed.rgb());
        }
    }
}
