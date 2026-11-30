package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicateType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProviderType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-F05: the native worldgen types a 26.x datapack names that 1.21.1 lacks, line ports of the native classes,
 * registered under {@code minecraft:} only when no other mod holds the id: features {@code spike} and
 * {@code block_blob}, block predicate {@code matching_biomes} and state provider {@code rule_based_state_provider}
 * (native getState: the first matching rule, else the fallback, else the block already there; the level comes from the
 * feature being placed, see {@code FeaturePlaceLevelMixin}). Field renames of native configs are handled by
 * {@link NativeWorldgenFormat}. Vanilla's own data does not use them, so nothing in vanilla generation changes.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeWorldgenTypes {
    /** The level of the features being placed on this thread (innermost last). */
    public static final ThreadLocal<Deque<WorldGenLevel>> PLACING = ThreadLocal.withInitial(ArrayDeque::new);

    public record SpikeConfiguration(BlockState state, BlockPredicate canPlaceOn, BlockPredicate canReplace) implements FeatureConfiguration {
        public static final Codec<SpikeConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(SpikeConfiguration::state),
            BlockPredicate.CODEC.fieldOf("can_place_on").forGetter(SpikeConfiguration::canPlaceOn),
            BlockPredicate.CODEC.fieldOf("can_replace").forGetter(SpikeConfiguration::canReplace)
        ).apply(i, SpikeConfiguration::new));
    }

    /** Native {@code SpikeFeature} (26.2; constants checked in the jar: 0.25F, 0.75F, 60, 50). */
    public static final class SpikeFeature extends Feature<SpikeConfiguration> {
        public SpikeFeature() {
            super(SpikeConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<SpikeConfiguration> context) {
            BlockPos origin = context.origin();
            RandomSource random = context.random();
            WorldGenLevel level = context.level();
            while (level.isEmptyBlock(origin) && origin.getY() > level.getMinBuildHeight() + 2) {
                origin = origin.below();
            }
            SpikeConfiguration config = context.config();
            if (!config.canPlaceOn().test(level, origin)) {
                return false;
            }
            origin = origin.above(random.nextInt(4));
            int height = random.nextInt(4) + 7;
            int width = height / 4 + random.nextInt(2);
            if (width > 1 && random.nextInt(60) == 0) {
                origin = origin.above(10 + random.nextInt(30));
            }
            for (int yOff = 0; yOff < height; yOff++) {
                float scale = (1.0F - (float) yOff / height) * width;
                int newWidth = Mth.ceil(scale);
                for (int xo = -newWidth; xo <= newWidth; xo++) {
                    float dx = Mth.abs(xo) - 0.25F;
                    for (int zo = -newWidth; zo <= newWidth; zo++) {
                        float dz = Mth.abs(zo) - 0.25F;
                        if ((xo == 0 && zo == 0 || !(dx * dx + dz * dz > scale * scale))
                            && (xo != -newWidth && xo != newWidth && zo != -newWidth && zo != newWidth || !(random.nextFloat() > 0.75F))) {
                            BlockPos positive = origin.offset(xo, yOff, zo);
                            BlockState state = level.getBlockState(positive);
                            if (state.isAir() || config.canReplace().test(level, positive)) {
                                this.setBlock(level, positive, config.state());
                            }
                            if (yOff != 0 && newWidth > 1) {
                                BlockPos negative = origin.offset(xo, -yOff, zo);
                                state = level.getBlockState(negative);
                                if (state.isAir() || config.canReplace().test(level, negative)) {
                                    this.setBlock(level, negative, config.state());
                                }
                            }
                        }
                    }
                }
            }
            int pillarWidth = width - 1;
            if (pillarWidth < 0) {
                pillarWidth = 0;
            } else if (pillarWidth > 1) {
                pillarWidth = 1;
            }
            for (int xo = -pillarWidth; xo <= pillarWidth; xo++) {
                for (int zo = -pillarWidth; zo <= pillarWidth; zo++) {
                    BlockPos cursor = origin.offset(xo, -1, zo);
                    int runLength = 50;
                    if (Math.abs(xo) == 1 && Math.abs(zo) == 1) {
                        runLength = random.nextInt(5);
                    }
                    while (cursor.getY() > 50) {
                        BlockState state = level.getBlockState(cursor);
                        if (!state.isAir() && !config.canReplace().test(level, cursor) && state != config.state()) {
                            break;
                        }
                        this.setBlock(level, cursor, config.state());
                        cursor = cursor.below();
                        if (--runLength <= 0) {
                            cursor = cursor.below(random.nextInt(5) + 1);
                            runLength = random.nextInt(5);
                        }
                    }
                }
            }
            return true;
        }
    }

    public record BlockBlobConfiguration(BlockState state, BlockPredicate canPlaceOn) implements FeatureConfiguration {
        public static final Codec<BlockBlobConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(BlockBlobConfiguration::state),
            BlockPredicate.CODEC.fieldOf("can_place_on").forGetter(BlockBlobConfiguration::canPlaceOn)
        ).apply(i, BlockBlobConfiguration::new));
    }

    /** Native {@code BlockBlobFeature} (26.2; constants checked in the jar: 0.333F, 0.5F). */
    public static final class BlockBlobFeature extends Feature<BlockBlobConfiguration> {
        public BlockBlobFeature() {
            super(BlockBlobConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<BlockBlobConfiguration> context) {
            BlockPos origin = context.origin();
            WorldGenLevel level = context.level();
            RandomSource random = context.random();
            BlockBlobConfiguration config = context.config();
            while (origin.getY() > level.getMinBuildHeight() + 3 && !config.canPlaceOn().test(level, origin.below())) {
                origin = origin.below();
            }
            if (origin.getY() <= level.getMinBuildHeight() + 3) {
                return false;
            }
            for (int c = 0; c < 3; c++) {
                int xr = random.nextInt(2);
                int yr = random.nextInt(2);
                int zr = random.nextInt(2);
                float tr = (xr + yr + zr) * 0.333F + 0.5F;
                for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-xr, -yr, -zr), origin.offset(xr, yr, zr))) {
                    if (pos.distSqr(origin) <= tr * tr) {
                        level.setBlock(pos, config.state(), 3);
                    }
                }
                origin = origin.offset(-1 + random.nextInt(2), -random.nextInt(2), -1 + random.nextInt(2));
            }
            return true;
        }
    }

    /** Native {@code MatchingBiomesPredicate}. */
    public record MatchingBiomes(HolderSet<Biome> biomes) implements BlockPredicate {
        public static final MapCodec<MatchingBiomes> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            RegistryCodecs.homogeneousList(Registries.BIOME).fieldOf("biomes").forGetter(MatchingBiomes::biomes)
        ).apply(i, MatchingBiomes::new));
        public static final BlockPredicateType<MatchingBiomes> TYPE = () -> CODEC;

        @Override
        public boolean test(WorldGenLevel level, BlockPos pos) {
            return this.biomes.contains(level.getBiome(pos));
        }

        @Override
        public BlockPredicateType<?> type() {
            return TYPE;
        }
    }

    /** Native {@code RuleBasedStateProvider} as a state provider type. */
    public static final class RuleBased extends BlockStateProvider {
        public record Rule(BlockPredicate ifTrue, BlockStateProvider then) {
            public static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPredicate.CODEC.fieldOf("if_true").forGetter(Rule::ifTrue),
                BlockStateProvider.CODEC.fieldOf("then").forGetter(Rule::then)
            ).apply(i, Rule::new));
        }

        public static final MapCodec<RuleBased> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BlockStateProvider.CODEC.optionalFieldOf("fallback").forGetter(p -> Optional.ofNullable(p.fallback)),
            Rule.CODEC.listOf().fieldOf("rules").forGetter(p -> p.rules)
        ).apply(i, (fallback, rules) -> new RuleBased(fallback.orElse(null), rules)));
        public static final BlockStateProviderType<RuleBased> TYPE = new BlockStateProviderType<>(CODEC);

        @Nullable
        private final BlockStateProvider fallback;
        private final List<Rule> rules;

        public RuleBased(@Nullable BlockStateProvider fallback, List<Rule> rules) {
            this.fallback = fallback;
            this.rules = rules;
        }

        @Override
        protected BlockStateProviderType<?> type() {
            return TYPE;
        }

        @Override
        public BlockState getState(RandomSource random, BlockPos pos) {
            WorldGenLevel level = PLACING.get().peekLast();
            if (level == null) {
                // outside feature placement no rule can be tested: only the fallback can answer
                return this.fallback != null ? this.fallback.getState(random, pos) : Blocks.AIR.defaultBlockState();
            }
            for (Rule rule : this.rules) {
                if (rule.ifTrue().test(level, pos)) {
                    return rule.then().getState(random, pos);
                }
            }
            return this.fallback != null ? this.fallback.getState(random, pos) : level.getBlockState(pos);
        }
    }

    public static final SpikeFeature SPIKE = new SpikeFeature();
    public static final BlockBlobFeature BLOCK_BLOB = new BlockBlobFeature();

    private NativeWorldgenTypes() {
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegister(RegisterEvent event) {
        event.register(Registries.FEATURE, helper -> {
            if (!BuiltInRegistries.FEATURE.containsKey(mc("spike"))) {
                helper.register(mc("spike"), SPIKE);
            }
            if (!BuiltInRegistries.FEATURE.containsKey(mc("block_blob"))) {
                helper.register(mc("block_blob"), BLOCK_BLOB);
            }
        });
        event.register(Registries.BLOCK_PREDICATE_TYPE, helper -> {
            if (!BuiltInRegistries.BLOCK_PREDICATE_TYPE.containsKey(mc("matching_biomes"))) {
                helper.register(mc("matching_biomes"), MatchingBiomes.TYPE);
            }
        });
        event.register(Registries.BLOCK_STATE_PROVIDER_TYPE, helper -> {
            if (!BuiltInRegistries.BLOCKSTATE_PROVIDER_TYPE.containsKey(mc("rule_based_state_provider"))) {
                helper.register(mc("rule_based_state_provider"), RuleBased.TYPE);
            }
        });
    }
}
