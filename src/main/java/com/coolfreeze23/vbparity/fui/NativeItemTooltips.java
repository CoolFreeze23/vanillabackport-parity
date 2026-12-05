package com.coolfreeze23.vbparity.fui;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.TooltipDisplay;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import net.neoforged.neoforge.common.util.AttributeUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 item tooltip providers that 1.21.1 lacks or draws only for some items (switch native_item_tooltips):
 * {@code ChargedProjectiles.addToTooltip}, {@code ItemContainerContents.addToTooltip}, {@code SeededContainerLoot.addToTooltip},
 * and the author line of the painting variants native registers without an author.
 */
public final class NativeItemTooltips {
    private NativeItemTooltips() {
    }

    /** Painting variants native registers with {@code hasAuthor = false} (PaintingVariants: wither, earth, wind, water, fire). */
    public static final Set<String> NO_AUTHOR_KEYS = Set.of("painting.minecraft.wither.author", "painting.minecraft.earth.author",
        "painting.minecraft.wind.author", "painting.minecraft.water.author", "painting.minecraft.fire.author");

    public static boolean on() {
        return FuiSwitches.itemTooltips();
    }

    /** Whether the stack's (add-on) tooltip_display shows the component. */
    public static boolean shows(ItemStack stack, DataComponentType<?> type) {
        TooltipDisplay display = NativeComponents.get(stack, NativeComponents.TOOLTIP_DISPLAY);
        return display == null || display.shows(type);
    }

    /**
     * Native SeededContainerLoot then ItemContainerContents tooltips (ItemStack.addDetailsToTooltip order). Native's keys
     * item.container.* are the 1.21.1 container.shulkerBox.* keys renamed at load (lang/deprecated.json), same text.
     */
    public static void addContainerLines(ItemStack stack, Consumer<Component> consumer) {
        if (stack.has(DataComponents.CONTAINER_LOOT) && shows(stack, DataComponents.CONTAINER_LOOT)) {
            consumer.accept(Component.translatable("container.shulkerBox.unknownContents"));
        }
        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents == null || !shows(stack, DataComponents.CONTAINER)) {
            return;
        }
        int lineCount = 0;
        int itemCount = 0;
        for (ItemStack item : contents.nonEmptyItems()) {
            itemCount++;
            if (lineCount <= 4) {
                lineCount++;
                consumer.accept(Component.translatable("container.shulkerBox.itemCount", item.getHoverName(), item.getCount()));
            }
        }
        if (itemCount - lineCount > 0) {
            consumer.accept(Component.translatable("container.shulkerBox.more", itemCount - lineCount).withStyle(ChatFormatting.ITALIC));
        }
    }

    /** Native ChargedProjectiles.addToTooltip: consecutive equal projectiles grouped, each group with its details. */
    public static void addChargedProjectiles(ItemStack crossbow, Item.TooltipContext context, List<Component> lines) {
        ChargedProjectiles projectiles = crossbow.get(DataComponents.CHARGED_PROJECTILES);
        if (projectiles == null || projectiles.isEmpty() || !shows(crossbow, DataComponents.CHARGED_PROJECTILES)) {
            return;
        }
        ItemStack current = null;
        int count = 0;
        for (ItemStack projectile : projectiles.getItems()) {
            if (current == null) {
                current = projectile;
                count = 1;
            } else if (ItemStack.matches(current, projectile)) {
                count++;
            } else {
                addProjectile(context, lines, current, count);
                current = projectile;
                count = 1;
            }
        }
        if (current != null) {
            addProjectile(context, lines, current, count);
        }
    }

    private static void addProjectile(Item.TooltipContext context, List<Component> lines, ItemStack projectile, int count) {
        if (count == 1) {
            lines.add(Component.translatable("item.minecraft.crossbow.projectile.single", projectile.getDisplayName()));
        } else {
            lines.add(Component.translatable("item.minecraft.crossbow.projectile.multiple", count, projectile.getDisplayName()));
        }
        List<Component> details = new ArrayList<>();
        addDetails(projectile, context, details);
        for (Component line : details) {
            lines.add(Component.literal("  ").append(line).withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * Native ItemStack.addDetailsToTooltip(context, display, null, TooltipFlag.NORMAL, ...) in 1.21.1 terms: the item's own
     * hover text (tipped-arrow effects, firework flight and explosions...), then the component lines 1.21.1 draws as providers.
     */
    private static void addDetails(ItemStack stack, Item.TooltipContext context, List<Component> out) {
        TooltipDisplay display = NativeComponents.get(stack, NativeComponents.TOOLTIP_DISPLAY);
        if (display != null && display.hideTooltip()) {
            return;
        }
        Consumer<Component> consumer = out::add;
        TooltipFlag flag = TooltipFlag.NORMAL;
        if (!stack.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP)) {
            stack.getItem().appendHoverText(stack, context, out, flag);
            if (on()) {
                addContainerLines(stack, consumer);
            }
        }
        stack.addToTooltip(DataComponents.JUKEBOX_PLAYABLE, context, consumer, flag);
        stack.addToTooltip(DataComponents.TRIM, context, consumer, flag);
        stack.addToTooltip(DataComponents.STORED_ENCHANTMENTS, context, consumer, flag);
        stack.addToTooltip(DataComponents.ENCHANTMENTS, context, consumer, flag);
        stack.addToTooltip(DataComponents.DYED_COLOR, context, consumer, flag);
        stack.addToTooltip(DataComponents.LORE, context, consumer, flag);
        if (display == null || display.shows(DataComponents.ATTRIBUTE_MODIFIERS)) {
            AttributeUtil.addAttributeTooltips(stack, consumer, AttributeTooltipContext.of(null, context, flag));
        }
        stack.addToTooltip(DataComponents.UNBREAKABLE, context, consumer, flag);
    }

    /** True when the line is one of the author lines native doesn't have. */
    public static boolean isRemovedAuthor(@Nullable Component line) {
        return line != null && line.getContents() instanceof TranslatableContents t && NO_AUTHOR_KEYS.contains(t.getKey());
    }
}
