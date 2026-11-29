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
                    if (!this.dye.test(stack) || !(stack.getItem() instanceof DyeItem)) {
                        return false;
                    }
                    hasDyes = true;
                }
            }
            return hasDyes && hasTarget;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            List<DyeItem> dyes = new ArrayList<>();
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
                    if (!this.dye.test(stack) || !(stack.getItem() instanceof DyeItem dyeItem)) {
                        return ItemStack.EMPTY;
                    }
                    dyes.add(dyeItem);
                }
            }
            if (target.isEmpty() || dyes.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack out = withOriginalComponents(this.result, target);
            ItemStack dyed = DyedItemColor.applyDyes(out, dyes);
            return dyed.isEmpty() ? ItemStack.EMPTY : dyed;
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
