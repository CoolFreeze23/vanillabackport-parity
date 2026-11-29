package com.coolfreeze23.vbparity.etrade;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * AI-VAR-D3: native wolves eat fish and rabbit stew. {@code #minecraft:wolf_food} ships the native entries
 * (meat, cod, cooked cod, salmon, cooked salmon, tropical fish, pufferfish, rabbit stew); with the
 * {@code native_wolf_food} switch off the entries of {@code #vbparity:native_wolf_food_additions} stop counting, which
 * gives 1.21.1's meat-only wolves. Feeding goes through native {@code Mob.usePlayerItem}, which hands back the stew's
 * bowl ({@code USE_REMAINDER}; 1.21.1 keeps it as the food's {@code using_converts_to}).
 */
public final class WolfFood {
    public static final TagKey<Item> NATIVE_ADDITIONS =
        TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("vbparity", "native_wolf_food_additions"));

    private WolfFood() {
    }

    public static boolean on() {
        return ParityConfig.NATIVE_WOLF_FOOD.get();
    }

    public static Optional<ItemStack> remainder(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food == null ? Optional.empty() : food.usingConvertsTo();
    }

    /** Native {@code Mob.usePlayerItem}: consume one, then {@code UseRemainder.convertIntoRemainder} into the hand. */
    public static void usePlayerItem(Player player, InteractionHand hand, ItemStack stack, Runnable consume) {
        int beforeUseCount = stack.getCount();
        Optional<ItemStack> remainder = remainder(stack);
        consume.run();
        if (remainder.isPresent()) {
            ItemStack newHandStack = stack;
            if (!player.hasInfiniteMaterials() && stack.getCount() < beforeUseCount) {
                ItemStack remainderStack = remainder.get().copy();
                if (stack.isEmpty()) {
                    newHandStack = remainderStack;
                } else if (player instanceof ServerPlayer serverPlayer && !serverPlayer.getInventory().add(remainderStack)) {
                    serverPlayer.drop(remainderStack, false);
                }
            }
            player.setItemInHand(hand, newHandStack);
        }
    }
}
