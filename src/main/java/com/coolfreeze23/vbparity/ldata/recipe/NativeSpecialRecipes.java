package com.coolfreeze23.vbparity.ldata.recipe;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.PotDecorations;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-R01 (c): line ports of the native special recipes whose behaviour comes from data fields: firework rocket,
 * firework star, firework star fade, book cloning, map extending, banner duplicate, shield decoration and decorated pot
 * (native {@code repair_item} has no fields). 1.21.1 hard-codes these recipes; a recipe file in the native format is
 * routed to the port by {@code rdata/NativeRecipeFormat} (serializers {@code vbparity:native_special_*}), so its field
 * values are honoured. 1.21.1-format files keep the 1.21.1 classes. Native {@code ItemStackTemplate} results are read
 * as 1.21.1 strict item stacks; the native {@code dye} component is read through the add-on's components (a dye item's
 * own colour while they are off).
 */
public final class NativeSpecialRecipes {
    /** Native special type to port serializer id. */
    public static final Map<String, ResourceLocation> ROUTES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, RecipeSerializer<?>> SERIALIZERS = new LinkedHashMap<>();

    static final Codec<ItemStack> RESULT = ItemStack.STRICT_CODEC;
    static final Codec<Ingredient> INGREDIENT = Ingredient.CODEC_NONEMPTY;

    /** The ingredient fields of each native special type (converted to the 1.21.1 ingredient syntax before decoding). */
    public static final Map<String, List<String>> INGREDIENT_FIELDS = Map.of(
        "minecraft:crafting_special_firework_rocket", List.of("shell", "fuel", "star"),
        "minecraft:crafting_special_firework_star", List.of("trail", "twinkle", "fuel", "dye"),
        "minecraft:crafting_special_firework_star_fade", List.of("target", "dye"),
        "minecraft:crafting_special_bookcloning", List.of("source", "material"),
        "minecraft:crafting_special_mapextending", List.of("map", "material"),
        "minecraft:crafting_special_bannerduplicate", List.of("banner"),
        "minecraft:crafting_special_shielddecoration", List.of("banner", "target"),
        "minecraft:crafting_decorated_pot", List.of("back", "left", "right", "front"));

    static {
        route("minecraft:crafting_special_firework_rocket", "native_special_firework_rocket", new PortSerializer<>(FireworkRocket.CODEC, FireworkRocket.STREAM_CODEC));
        route("minecraft:crafting_special_firework_star", "native_special_firework_star", new PortSerializer<>(FireworkStar.CODEC, FireworkStar.STREAM_CODEC));
        route("minecraft:crafting_special_firework_star_fade", "native_special_firework_star_fade", new PortSerializer<>(FireworkStarFade.CODEC, FireworkStarFade.STREAM_CODEC));
        route("minecraft:crafting_special_bookcloning", "native_special_bookcloning", new PortSerializer<>(BookCloning.CODEC, BookCloning.STREAM_CODEC));
        route("minecraft:crafting_special_mapextending", "native_special_mapextending", new PortSerializer<>(MapExtending.CODEC, MapExtending.STREAM_CODEC));
        route("minecraft:crafting_special_bannerduplicate", "native_special_bannerduplicate", new PortSerializer<>(BannerDuplicate.CODEC, BannerDuplicate.STREAM_CODEC));
        route("minecraft:crafting_special_shielddecoration", "native_special_shielddecoration", new PortSerializer<>(ShieldDecoration.CODEC, ShieldDecoration.STREAM_CODEC));
        route("minecraft:crafting_decorated_pot", "native_decorated_pot", new PortSerializer<>(DecoratedPot.CODEC, DecoratedPot.STREAM_CODEC));
    }

    private NativeSpecialRecipes() {
    }

    private static void route(String nativeType, String path, RecipeSerializer<?> serializer) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, path);
        ROUTES.put(nativeType, id);
        SERIALIZERS.put(id, serializer);
    }

    static RecipeSerializer<?> serializerFor(String nativeType) {
        return SERIALIZERS.get(ROUTES.get(nativeType));
    }

    /** A plain serializer object (not an anonymous class, so the type has a readable name). */
    public static final class PortSerializer<T extends CustomRecipe> implements RecipeSerializer<T> {
        private final MapCodec<T> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, T> stream;

        PortSerializer(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> stream) {
            this.codec = codec;
            this.stream = stream;
        }

        @Override
        public MapCodec<T> codec() {
            return this.codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
            return this.stream;
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        private Registration() {
        }

        @SubscribeEvent
        static void onRegister(RegisterEvent event) {
            event.register(Registries.RECIPE_SERIALIZER, helper -> SERIALIZERS.forEach(helper::register));
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Native {@code ItemStackTemplate.apply(count, patch)}: the patch, then the template's own components. */
    static ItemStack apply(ItemStack template, int count, DataComponentPatch patch) {
        ItemStack result = new ItemStack(template.getItemHolder(), count, patch);
        result.applyComponents(template.getComponentsPatch());
        return result;
    }

    /** Native {@code TransmuteRecipe.createWithOriginalComponents(template, input, extraCount)}. */
    static ItemStack withOriginalComponents(ItemStack template, ItemStack input, int extraCount) {
        return apply(template, template.getCount() + extraCount, input.getComponentsPatch());
    }

    /** The native {@code dye} component of a stack (a dye item's colour while the add-on's components are off). */
    @Nullable
    static DyeColor dye(ItemStack stack) {
        DyeColor component = NativeComponents.get(stack, NativeComponents.DYE);
        if (component != null) {
            return component;
        }
        return stack.getItem() instanceof DyeItem dyeItem ? dyeItem.getDyeColor() : null;
    }

    // ------------------------------------------------------------------ firework rocket

    public static final class FireworkRocket extends CustomRecipe {
        public static final MapCodec<FireworkRocket> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("shell").forGetter(o -> o.shell),
                INGREDIENT.fieldOf("fuel").forGetter(o -> o.fuel),
                INGREDIENT.fieldOf("star").forGetter(o -> o.star),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, FireworkRocket::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, FireworkRocket> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.shell, Ingredient.CONTENTS_STREAM_CODEC, o -> o.fuel,
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.star, ItemStack.STREAM_CODEC, o -> o.result, FireworkRocket::new);
        final Ingredient shell;
        final Ingredient fuel;
        final Ingredient star;
        final ItemStack result;

        public FireworkRocket(Ingredient shell, Ingredient fuel, Ingredient star, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.shell = shell;
            this.fuel = fuel;
            this.star = star;
            this.result = result;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() < 2) {
                return false;
            }
            boolean hasShell = false;
            int fuelCount = 0;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.shell.test(stack)) {
                    if (hasShell) {
                        return false;
                    }
                    hasShell = true;
                } else if (this.fuel.test(stack)) {
                    if (++fuelCount > 3) {
                        return false;
                    }
                } else if (!this.star.test(stack)) {
                    return false;
                }
            }
            return hasShell && fuelCount >= 1;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            List<FireworkExplosion> explosions = new ArrayList<>();
            int fuelCount = 0;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.fuel.test(stack)) {
                    fuelCount++;
                } else if (this.star.test(stack)) {
                    FireworkExplosion explosion = stack.get(DataComponents.FIREWORK_EXPLOSION);
                    if (explosion != null) {
                        explosions.add(explosion);
                    }
                }
            }
            return apply(this.result, this.result.getCount(),
                DataComponentPatch.builder().set(DataComponents.FIREWORKS, new Fireworks(fuelCount, explosions)).build());
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_firework_rocket");
        }
    }

    // ------------------------------------------------------------------ firework star

    public static final class FireworkStar extends CustomRecipe {
        static final Codec<Map<FireworkExplosion.Shape, Ingredient>> SHAPES_CODEC =
            Codec.simpleMap(FireworkExplosion.Shape.CODEC, INGREDIENT, StringRepresentable.keys(FireworkExplosion.Shape.values())).codec();
        public static final MapCodec<FireworkStar> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                SHAPES_CODEC.fieldOf("shapes").forGetter(o -> o.shapes),
                INGREDIENT.fieldOf("trail").forGetter(o -> o.trail),
                INGREDIENT.fieldOf("twinkle").forGetter(o -> o.twinkle),
                INGREDIENT.fieldOf("fuel").forGetter(o -> o.fuel),
                INGREDIENT.fieldOf("dye").forGetter(o -> o.dye),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, FireworkStar::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, FireworkStar> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, FireworkExplosion.Shape.STREAM_CODEC, Ingredient.CONTENTS_STREAM_CODEC), o -> o.shapes,
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.trail, Ingredient.CONTENTS_STREAM_CODEC, o -> o.twinkle,
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.fuel, Ingredient.CONTENTS_STREAM_CODEC, o -> o.dye,
            ItemStack.STREAM_CODEC, o -> o.result, FireworkStar::new);
        final Map<FireworkExplosion.Shape, Ingredient> shapes;
        final Ingredient trail;
        final Ingredient twinkle;
        final Ingredient fuel;
        final Ingredient dye;
        final ItemStack result;

        public FireworkStar(Map<FireworkExplosion.Shape, Ingredient> shapes, Ingredient trail, Ingredient twinkle, Ingredient fuel, Ingredient dye,
                            ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.shapes = shapes;
            this.trail = trail;
            this.twinkle = twinkle;
            this.fuel = fuel;
            this.dye = dye;
            this.result = result;
        }

        @Nullable
        private FireworkExplosion.Shape findShape(ItemStack stack) {
            for (Map.Entry<FireworkExplosion.Shape, Ingredient> e : this.shapes.entrySet()) {
                if (e.getValue().test(stack)) {
                    return e.getKey();
                }
            }
            return null;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() < 2) {
                return false;
            }
            boolean hasFuel = false;
            boolean hasDye = false;
            boolean hasShape = false;
            boolean hasTrail = false;
            boolean hasTwinkle = false;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.twinkle.test(stack)) {
                    if (hasTwinkle) {
                        return false;
                    }
                    hasTwinkle = true;
                } else if (this.trail.test(stack)) {
                    if (hasTrail) {
                        return false;
                    }
                    hasTrail = true;
                } else if (this.fuel.test(stack)) {
                    if (hasFuel) {
                        return false;
                    }
                    hasFuel = true;
                } else if (this.dye.test(stack) && dye(stack) != null) {
                    hasDye = true;
                } else {
                    if (this.findShape(stack) == null || hasShape) {
                        return false;
                    }
                    hasShape = true;
                }
            }
            return hasFuel && hasDye;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            FireworkExplosion.Shape shape = FireworkExplosion.Shape.SMALL_BALL;
            boolean hasTwinkle = false;
            boolean hasTrail = false;
            IntList colors = new IntArrayList();
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                FireworkExplosion.Shape maybeShape = this.findShape(stack);
                if (maybeShape != null) {
                    shape = maybeShape;
                } else if (this.twinkle.test(stack)) {
                    hasTwinkle = true;
                } else if (this.trail.test(stack)) {
                    hasTrail = true;
                } else if (this.dye.test(stack)) {
                    DyeColor color = dye(stack);
                    colors.add((color != null ? color : DyeColor.WHITE).getFireworkColor());
                }
            }
            return apply(this.result, this.result.getCount(), DataComponentPatch.builder()
                .set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(shape, colors, IntList.of(), hasTrail, hasTwinkle)).build());
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_firework_star");
        }
    }

    // ------------------------------------------------------------------ firework star fade

    public static final class FireworkStarFade extends CustomRecipe {
        public static final MapCodec<FireworkStarFade> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("target").forGetter(o -> o.target),
                INGREDIENT.fieldOf("dye").forGetter(o -> o.dye),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, FireworkStarFade::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, FireworkStarFade> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.target, Ingredient.CONTENTS_STREAM_CODEC, o -> o.dye,
            ItemStack.STREAM_CODEC, o -> o.result, FireworkStarFade::new);
        final Ingredient target;
        final Ingredient dye;
        final ItemStack result;

        public FireworkStarFade(Ingredient target, Ingredient dye, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.target = target;
            this.dye = dye;
            this.result = result;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() < 2) {
                return false;
            }
            boolean hasDye = false;
            boolean hasTarget = false;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.dye.test(stack) && dye(stack) != null) {
                    hasDye = true;
                } else {
                    if (!this.target.test(stack) || hasTarget) {
                        return false;
                    }
                    hasTarget = true;
                }
            }
            return hasTarget && hasDye;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            IntList colors = new IntArrayList();
            ItemStack targetStack = null;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.dye.test(stack)) {
                    DyeColor color = dye(stack);
                    colors.add((color != null ? color : DyeColor.WHITE).getFireworkColor());
                } else if (this.target.test(stack)) {
                    targetStack = stack;
                }
            }
            if (targetStack == null || colors.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack result = withOriginalComponents(this.result, targetStack, 0);
            result.update(DataComponents.FIREWORK_EXPLOSION, FireworkExplosion.DEFAULT, colors, FireworkExplosion::withFadeColors);
            return result;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_firework_star_fade");
        }
    }

    // ------------------------------------------------------------------ book cloning

    public static final class BookCloning extends CustomRecipe {
        static final MinMaxBounds.Ints DEFAULT_GENERATIONS = MinMaxBounds.Ints.between(0, 1);
        /** Native: allowed_generations must lie within 0..2. */
        static final Codec<MinMaxBounds.Ints> GENERATIONS_CODEC = MinMaxBounds.Ints.CODEC.validate(BookCloning::validateGenerations);
        static final StreamCodec<ByteBuf, MinMaxBounds.Ints> GENERATIONS_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), MinMaxBounds.Ints::min, ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), MinMaxBounds.Ints::max,
            BookCloning::bounds);
        public static final MapCodec<BookCloning> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("source").forGetter(o -> o.source),
                INGREDIENT.fieldOf("material").forGetter(o -> o.material),
                GENERATIONS_CODEC.optionalFieldOf("allowed_generations", DEFAULT_GENERATIONS).forGetter(o -> o.allowedGenerations),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, BookCloning::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, BookCloning> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.source, Ingredient.CONTENTS_STREAM_CODEC, o -> o.material,
            GENERATIONS_STREAM_CODEC, o -> o.allowedGenerations, ItemStack.STREAM_CODEC, o -> o.result, BookCloning::new);
        final Ingredient source;
        final Ingredient material;
        final MinMaxBounds.Ints allowedGenerations;
        final ItemStack result;

        public BookCloning(Ingredient source, Ingredient material, MinMaxBounds.Ints allowedGenerations, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.source = source;
            this.material = material;
            this.allowedGenerations = allowedGenerations;
            this.result = result;
        }

        private static DataResult<MinMaxBounds.Ints> validateGenerations(MinMaxBounds.Ints bounds) {
            // native validateContainedInRange(0..2): an open side is never enclosed
            if (bounds.min().isEmpty() || bounds.max().isEmpty() || bounds.min().get() < 0 || bounds.max().get() > 2) {
                return DataResult.error(() -> "Range must be within [0..2], but was " + bounds.min() + ".." + bounds.max());
            }
            return DataResult.success(bounds);
        }

        private static MinMaxBounds.Ints bounds(Optional<Integer> min, Optional<Integer> max) {
            if (min.isPresent() && max.isPresent()) {
                return MinMaxBounds.Ints.between(min.get(), max.get());
            }
            if (min.isPresent()) {
                return MinMaxBounds.Ints.atLeast(min.get());
            }
            return max.map(MinMaxBounds.Ints::atMost).orElse(MinMaxBounds.Ints.ANY);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() < 2) {
                return false;
            }
            boolean hasMaterial = false;
            boolean hasSource = false;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.source.test(stack)) {
                    WrittenBookContent content = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
                    if (content == null || !this.allowedGenerations.matches(content.generation()) || hasSource) {
                        return false;
                    }
                    hasSource = true;
                } else {
                    if (!this.material.test(stack)) {
                        return false;
                    }
                    hasMaterial = true;
                }
            }
            return hasSource && hasMaterial;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            int count = 0;
            ItemStack source = ItemStack.EMPTY;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.source.test(stack) && stack.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
                    if (!source.isEmpty()) {
                        return ItemStack.EMPTY;
                    }
                    source = stack;
                } else {
                    if (!this.material.test(stack)) {
                        return ItemStack.EMPTY;
                    }
                    count++;
                }
            }
            WrittenBookContent content = source.get(DataComponents.WRITTEN_BOOK_CONTENT);
            if (content == null) {
                return ItemStack.EMPTY;
            }
            // native craftCopy: one generation more
            WrittenBookContent copied = new WrittenBookContent(content.title(), content.author(), content.generation() + 1, content.pages(), content.resolved());
            ItemStack result = withOriginalComponents(this.result, source, count - 1);
            result.set(DataComponents.WRITTEN_BOOK_CONTENT, copied);
            return result;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> result = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int slot = 0; slot < result.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.hasCraftingRemainingItem()) {
                    result.set(slot, stack.getCraftingRemainingItem());
                } else if (stack.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
                    result.set(slot, stack.copyWithCount(1));
                    break;
                }
            }
            return result;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width >= 3 && height >= 3;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_bookcloning");
        }
    }

    // ------------------------------------------------------------------ map extending

    public static final class MapExtending extends CustomRecipe {
        public static final MapCodec<MapExtending> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("map").forGetter(o -> o.map),
                INGREDIENT.fieldOf("material").forGetter(o -> o.material),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, MapExtending::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, MapExtending> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.map, Ingredient.CONTENTS_STREAM_CODEC, o -> o.material,
            ItemStack.STREAM_CODEC, o -> o.result, MapExtending::new);
        final Ingredient map;
        final Ingredient material;
        final ItemStack result;
        private final ShapedRecipePattern pattern;

        public MapExtending(Ingredient map, Ingredient material, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.map = map;
            this.material = material;
            this.result = result;
            this.pattern = ShapedRecipePattern.of(Map.of('#', material, 'x', map), "###", "#x#", "###");
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (!this.pattern.matches(input)) {
                return false;
            }
            ItemStack map = findFilledMap(input);
            if (map.isEmpty()) {
                return false;
            }
            MapItemSavedData data = MapItem.getSavedData(map, level);
            return data != null && !data.isExplorationMap() && data.scale < 4;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack map = withOriginalComponents(this.result, findFilledMap(input), 0);
            map.set(DataComponents.MAP_POST_PROCESSING, MapPostProcessing.SCALE);
            return map;
        }

        private static ItemStack findFilledMap(CraftingInput input) {
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.has(DataComponents.MAP_ID)) {
                    return stack;
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width >= 3 && height >= 3;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_mapextending");
        }
    }

    // ------------------------------------------------------------------ banner duplicate

    public static final class BannerDuplicate extends CustomRecipe {
        public static final MapCodec<BannerDuplicate> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("banner").forGetter(o -> o.banner),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, BannerDuplicate::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, BannerDuplicate> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.banner, ItemStack.STREAM_CODEC, o -> o.result, BannerDuplicate::new);
        final Ingredient banner;
        final ItemStack result;

        public BannerDuplicate(Ingredient banner, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.banner = banner;
            this.result = result;
        }

        private static int patternCount(ItemStack stack) {
            return stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers().size();
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() != 2) {
                return false;
            }
            DyeColor color = null;
            boolean hasTarget = false;
            boolean hasSource = false;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (!this.banner.test(stack) || !(stack.getItem() instanceof BannerItem bannerItem)) {
                    return false;
                }
                if (color == null) {
                    color = bannerItem.getColor();
                } else if (color != bannerItem.getColor()) {
                    return false;
                }
                int patterns = patternCount(stack);
                if (patterns > 6) {
                    return false;
                }
                if (patterns > 0) {
                    if (hasSource) {
                        return false;
                    }
                    hasSource = true;
                } else {
                    if (hasTarget) {
                        return false;
                    }
                    hasTarget = true;
                }
            }
            return hasSource && hasTarget;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (!stack.isEmpty()) {
                    int patterns = patternCount(stack);
                    if (patterns > 0 && patterns <= 6) {
                        return withOriginalComponents(this.result, stack, 0);
                    }
                }
            }
            return ItemStack.EMPTY;
        }

        @Override
        public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
            NonNullList<ItemStack> result = NonNullList.withSize(input.size(), ItemStack.EMPTY);
            for (int slot = 0; slot < result.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.hasCraftingRemainingItem()) {
                    result.set(slot, stack.getCraftingRemainingItem());
                } else if (patternCount(stack) > 0) {
                    result.set(slot, stack.copyWithCount(1));
                }
            }
            return result;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_bannerduplicate");
        }
    }

    // ------------------------------------------------------------------ shield decoration

    public static final class ShieldDecoration extends CustomRecipe {
        public static final MapCodec<ShieldDecoration> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("banner").forGetter(o -> o.banner),
                INGREDIENT.fieldOf("target").forGetter(o -> o.target),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, ShieldDecoration::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShieldDecoration> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.banner, Ingredient.CONTENTS_STREAM_CODEC, o -> o.target,
            ItemStack.STREAM_CODEC, o -> o.result, ShieldDecoration::new);
        final Ingredient banner;
        final Ingredient target;
        final ItemStack result;

        public ShieldDecoration(Ingredient banner, Ingredient target, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.banner = banner;
            this.target = target;
            this.result = result;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() != 2) {
                return false;
            }
            boolean hasClearTarget = false;
            boolean hasPatternBanner = false;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.banner.test(stack) && stack.getItem() instanceof BannerItem) {
                    if (hasPatternBanner) {
                        return false;
                    }
                    hasPatternBanner = true;
                } else {
                    if (!this.target.test(stack) || hasClearTarget) {
                        return false;
                    }
                    if (!stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers().isEmpty()) {
                        return false;
                    }
                    hasClearTarget = true;
                }
            }
            return hasClearTarget && hasPatternBanner;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            BannerPatternLayers patterns = null;
            DyeColor baseColor = DyeColor.WHITE;
            ItemStack target = ItemStack.EMPTY;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.banner.test(stack) && stack.getItem() instanceof BannerItem bannerItem) {
                    patterns = stack.get(DataComponents.BANNER_PATTERNS);
                    baseColor = bannerItem.getColor();
                } else if (this.target.test(stack)) {
                    target = stack;
                }
            }
            ItemStack result = withOriginalComponents(this.result, target, 0);
            result.set(DataComponents.BANNER_PATTERNS, patterns);
            result.set(DataComponents.BASE_COLOR, baseColor);
            return result;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_special_shielddecoration");
        }
    }

    // ------------------------------------------------------------------ decorated pot

    public static final class DecoratedPot extends CustomRecipe {
        public static final MapCodec<DecoratedPot> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                INGREDIENT.fieldOf("back").forGetter(o -> o.back),
                INGREDIENT.fieldOf("left").forGetter(o -> o.left),
                INGREDIENT.fieldOf("right").forGetter(o -> o.right),
                INGREDIENT.fieldOf("front").forGetter(o -> o.front),
                RESULT.fieldOf("result").forGetter(o -> o.result))
            .apply(i, DecoratedPot::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, DecoratedPot> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.back, Ingredient.CONTENTS_STREAM_CODEC, o -> o.left,
            Ingredient.CONTENTS_STREAM_CODEC, o -> o.right, Ingredient.CONTENTS_STREAM_CODEC, o -> o.front,
            ItemStack.STREAM_CODEC, o -> o.result, DecoratedPot::new);
        final Ingredient back;
        final Ingredient left;
        final Ingredient right;
        final Ingredient front;
        final ItemStack result;

        public DecoratedPot(Ingredient back, Ingredient left, Ingredient right, Ingredient front, ItemStack result) {
            super(CraftingBookCategory.MISC);
            this.back = back;
            this.left = left;
            this.right = right;
            this.front = front;
            this.result = result;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return input.width() == 3 && input.height() == 3 && input.ingredientCount() == 4
                && this.back.test(input.getItem(1, 0)) && this.left.test(input.getItem(0, 1))
                && this.right.test(input.getItem(2, 1)) && this.front.test(input.getItem(1, 2));
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            PotDecorations decorations = new PotDecorations(input.getItem(1, 0).getItem(), input.getItem(0, 1).getItem(),
                input.getItem(2, 1).getItem(), input.getItem(1, 2).getItem());
            return apply(this.result, this.result.getCount(), DataComponentPatch.builder().set(DataComponents.POT_DECORATIONS, decorations).build());
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width == 3 && height == 3;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return serializerFor("minecraft:crafting_decorated_pot");
        }
    }
}
