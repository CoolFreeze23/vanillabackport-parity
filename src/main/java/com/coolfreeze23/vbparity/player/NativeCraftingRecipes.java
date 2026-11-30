package com.coolfreeze23.vbparity.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * VP-IC02: ports of the current game's {@code minecraft:crafting_dye} (DyeRecipe) and {@code minecraft:crafting_imbue}
 * (ImbueRecipe). They are normal recipe-book recipes (not special), so armour dyeing and tipped arrows show in the
 * recipe book, unlock through advancements and obey limited crafting. Ingredients use the 1.21.1 format.
 */
public final class NativeCraftingRecipes {
    private NativeCraftingRecipes() {
    }

    /** Native createWithOriginalComponents: the input's component patch, then the result's own components. */
    static ItemStack withOriginalComponents(ItemStack result, ItemStack input) {
        ItemStack out = new ItemStack(result.getItemHolder(), result.getCount(), input.getComponentsPatch());
        out.applyComponents(result.getComponentsPatch());
        return out;
    }

    public static final class Dye implements CraftingRecipe {
        public static final MapCodec<Dye> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(r -> r.category),
                Ingredient.CODEC_NONEMPTY.fieldOf("target").forGetter(r -> r.target),
                Ingredient.CODEC_NONEMPTY.fieldOf("dye").forGetter(r -> r.dye),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result))
            .apply(i, Dye::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Dye> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, r -> r.group,
            CraftingBookCategory.STREAM_CODEC, r -> r.category,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.target,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.dye,
            ItemStack.STREAM_CODEC, r -> r.result,
            Dye::new);
        public static final RecipeSerializer<Dye> SERIALIZER = new RecipeSerializer<>() {
            @Override
            public MapCodec<Dye> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, Dye> streamCodec() {
                return STREAM_CODEC;
            }
        };

        final String group;
        final CraftingBookCategory category;
        final Ingredient target;
        final Ingredient dye;
        final ItemStack result;

        public Dye(String group, CraftingBookCategory category, Ingredient target, Ingredient dye, ItemStack result) {
            this.group = group;
            this.category = category;
            this.target = target;
            this.dye = dye;
            this.result = result;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.ingredientCount() < 2) {
                return false;
            }
            boolean hasTarget = false;
            boolean hasDyes = false;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.target.test(stack)) {
                    if (hasTarget) {
                        return false;
                    }
                    hasTarget = true;
                } else {
                    // native: the dye ingredient and a dye component (DATA-R05); a plain DyeItem stands in while the
                    // add-on's components are off
                    if (!this.dye.test(stack) || dyeColor(stack) == null) {
                        return false;
                    }
                    hasDyes = true;
                }
            }
            return hasDyes && hasTarget;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            List<DyeColor> dyes = new ArrayList<>();
            ItemStack target = ItemStack.EMPTY;
            for (int slot = 0; slot < input.size(); slot++) {
                ItemStack stack = input.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                if (this.target.test(stack)) {
                    if (!target.isEmpty()) {
                        return ItemStack.EMPTY;
                    }
                    target = stack;
                } else {
                    if (!this.dye.test(stack)) {
                        return ItemStack.EMPTY;
                    }
                    // native: stack.getOrDefault(DYE, WHITE)
                    DyeColor color = dyeColor(stack);
                    dyes.add(color != null ? color : DyeColor.WHITE);
                }
            }
            if (target.isEmpty() || dyes.isEmpty()) {
                return ItemStack.EMPTY;
            }
            // native DyeRecipe: the colour of the target's current dye mixed with the dyes, no #dyeable gate (DATA-R05)
            DyedItemColor current = target.get(DataComponents.DYED_COLOR);
            ItemStack out = withOriginalComponents(this.result, target);
            out.set(DataComponents.DYED_COLOR, new DyedItemColor(mixDyes(current, dyes), current == null || current.showInTooltip()));
            return out;
        }

        /** The dye colour of a dye stack: its native {@code dye} component, else a DyeItem's colour; null for neither. */
        @org.jetbrains.annotations.Nullable
        static DyeColor dyeColor(ItemStack stack) {
            DyeColor component = com.coolfreeze23.vbparity.systems.component.NativeComponents.get(stack,
                com.coolfreeze23.vbparity.systems.component.NativeComponents.DYE);
            if (component != null) {
                return component;
            }
            return stack.getItem() instanceof DyeItem dyeItem ? dyeItem.getDyeColor() : null;
        }

        /** Native {@code DyedItemColor.applyDyes(currentDye, dyes)}: the same averaging as 1.21.1, as an rgb value. */
        static int mixDyes(@org.jetbrains.annotations.Nullable DyedItemColor current, List<DyeColor> dyes) {
            int redTotal = 0;
            int greenTotal = 0;
            int blueTotal = 0;
            int intensityTotal = 0;
            int colorCount = 0;
            if (current != null) {
                int red = net.minecraft.util.FastColor.ARGB32.red(current.rgb());
                int green = net.minecraft.util.FastColor.ARGB32.green(current.rgb());
                int blue = net.minecraft.util.FastColor.ARGB32.blue(current.rgb());
                intensityTotal += Math.max(red, Math.max(green, blue));
                redTotal += red;
                greenTotal += green;
                blueTotal += blue;
                colorCount++;
            }
            for (DyeColor dye : dyes) {
                int color = dye.getTextureDiffuseColor();
                int red = net.minecraft.util.FastColor.ARGB32.red(color);
                int green = net.minecraft.util.FastColor.ARGB32.green(color);
                int blue = net.minecraft.util.FastColor.ARGB32.blue(color);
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
            return net.minecraft.util.FastColor.ARGB32.color(0, red, green, blue);
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return this.result.copy();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            return NonNullList.of(Ingredient.EMPTY, this.target, this.dye);
        }

        @Override
        public String getGroup() {
            return this.group;
        }

        @Override
        public CraftingBookCategory category() {
            return this.category;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SERIALIZER;
        }
    }

    public static final class Imbue implements CraftingRecipe {
        public static final MapCodec<Imbue> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.optionalFieldOf("group", "").forGetter(r -> r.group),
                CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(r -> r.category),
                Ingredient.CODEC_NONEMPTY.fieldOf("source").forGetter(r -> r.source),
                Ingredient.CODEC_NONEMPTY.fieldOf("material").forGetter(r -> r.material),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result))
            .apply(i, Imbue::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Imbue> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, r -> r.group,
            CraftingBookCategory.STREAM_CODEC, r -> r.category,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.source,
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.material,
            ItemStack.STREAM_CODEC, r -> r.result,
            Imbue::new);
        public static final RecipeSerializer<Imbue> SERIALIZER = new RecipeSerializer<>() {
            @Override
            public MapCodec<Imbue> codec() {
                return CODEC;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, Imbue> streamCodec() {
                return STREAM_CODEC;
            }
        };

        final String group;
        final CraftingBookCategory category;
        final Ingredient source;
        final Ingredient material;
        final ItemStack result;

        public Imbue(String group, CraftingBookCategory category, Ingredient source, Ingredient material, ItemStack result) {
            this.group = group;
            this.category = category;
            this.source = source;
            this.material = material;
            this.result = result;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.width() != 3 || input.height() != 3 || input.ingredientCount() != 9) {
                return false;
            }
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    ItemStack stack = input.getItem(x, y);
                    if (stack.isEmpty()) {
                        return false;
                    }
                    Ingredient ingredient = x == 1 && y == 1 ? this.source : this.material;
                    if (!ingredient.test(stack)) {
                        return false;
                    }
                }
            }
            return true;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack source = input.getItem(1, 1);
            ItemStack out = this.result.copy();
            out.set(DataComponents.POTION_CONTENTS, source.get(DataComponents.POTION_CONTENTS));
            return out;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width >= 3 && height >= 3;
        }

        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return this.result.copy();
        }

        @Override
        public NonNullList<Ingredient> getIngredients() {
            Ingredient m = this.material;
            return NonNullList.of(Ingredient.EMPTY, m, m, m, m, this.source, m, m, m, m);
        }

        @Override
        public String getGroup() {
            return this.group;
        }

        @Override
        public CraftingBookCategory category() {
            return this.category;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SERIALIZER;
        }
    }
}
