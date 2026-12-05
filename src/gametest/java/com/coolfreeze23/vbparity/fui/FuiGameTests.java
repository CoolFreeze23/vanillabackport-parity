package com.coolfreeze23.vbparity.fui;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Item tooltips of the final client/UI round (switch native_item_tooltips): server-side tooltip lines. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class FuiGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static <R> R with(boolean on, Supplier<R> body) {
        boolean previous = ParityConfig.NATIVE_ITEM_TOOLTIPS.get();
        ParityConfig.NATIVE_ITEM_TOOLTIPS.set(on);
        try {
            return body.get();
        } finally {
            ParityConfig.NATIVE_ITEM_TOOLTIPS.set(previous);
        }
    }

    private static List<Component> lines(GameTestHelper helper, ItemStack stack, boolean on) {
        Item.TooltipContext ctx = Item.TooltipContext.of(helper.getLevel());
        return with(on, () -> stack.getTooltipLines(ctx, null, TooltipFlag.NORMAL));
    }

    /** The lines whose (top-level) translation key is the given one. */
    private static List<TranslatableContents> keyed(List<Component> lines, String key) {
        List<TranslatableContents> out = new ArrayList<>();
        for (Component line : lines) {
            if (line.getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                out.add(t);
            }
        }
        return out;
    }

    private static ItemStack parse(GameTestHelper helper, String input) {
        try {
            ItemParser.ItemResult result = new ItemParser(helper.getLevel().registryAccess()).parse(new StringReader(input));
            return new ItemStack(result.item(), 1, result.components());
        } catch (Exception e) {
            throw new GameTestAssertException("could not parse " + input + ": " + e.getMessage());
        }
    }

    /**
     * FIN-ITEMS-03: native ChargedProjectiles tooltip. Three equal arrows read "Projectile: 3 x [Arrow]"; a mixed load
     * lists every group, and a tipped arrow's effect line follows it, indented by two spaces.
     */
    @GameTest(template = T)
    public static void fui_crossbow_projectile_tooltip(GameTestHelper helper) {
        ItemStack multishot = new ItemStack(Items.CROSSBOW);
        multishot.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.of(List.of(new ItemStack(Items.ARROW), new ItemStack(Items.ARROW), new ItemStack(Items.ARROW))));
        List<Component> on = lines(helper, multishot, true);
        List<TranslatableContents> multiple = keyed(on, "item.minecraft.crossbow.projectile.multiple");
        check(multiple.size() == 1 && Integer.valueOf(3).equals(multiple.get(0).getArgs()[0]),
            "three arrows: expected one 'Projectile: 3 x' line, got " + on);
        check(keyed(on, "item.minecraft.crossbow.projectile").isEmpty(), "the 1.21.1 'Projectile:' line is still there");

        ItemStack mixed = new ItemStack(Items.CROSSBOW);
        ItemStack poisonArrow = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON);
        mixed.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(List.of(new ItemStack(Items.ARROW), poisonArrow)));
        List<Component> mixedOn = lines(helper, mixed, true);
        List<TranslatableContents> singles = keyed(mixedOn, "item.minecraft.crossbow.projectile.single");
        check(singles.size() == 2, "mixed load: expected two 'Projectile: %s' lines, got " + mixedOn);
        String poisonName = poisonArrow.getDisplayName().getString();
        int tipped = -1;
        for (int i = 0; i < mixedOn.size(); i++) {
            if (mixedOn.get(i).getContents() instanceof TranslatableContents t && t.getKey().equals("item.minecraft.crossbow.projectile.single")
                && t.getArgs()[0] instanceof Component name && name.getString().equals(poisonName)) {
                tipped = i;
            }
        }
        check(tipped >= 0 && tipped + 1 < mixedOn.size() && mixedOn.get(tipped + 1).getString().startsWith("  "),
            "mixed load: the tipped arrow's effect line does not follow it indented: " + mixedOn);

        List<Component> off = lines(helper, multishot, false);
        check(keyed(off, "item.minecraft.crossbow.projectile.multiple").isEmpty(), "switch off: native crossbow lines");
        helper.succeed();
    }

    /**
     * FIN-ITEMS-04: native container / container_loot providers run for every item. A chest with seven stacks lists five
     * plus "and 2 more..."; a barrel with a loot table shows "???????"; a shulker box keeps exactly one set of lines.
     */
    @GameTest(template = T)
    public static void fui_container_tooltip_any_item(GameTestHelper helper) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            items.add(new ItemStack(Items.DIRT, i + 1));
        }
        ItemStack chest = new ItemStack(Items.CHEST);
        chest.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        List<Component> on = lines(helper, chest, true);
        check(keyed(on, "container.shulkerBox.itemCount").size() == 5, "chest: expected five content lines, got " + on);
        List<TranslatableContents> more = keyed(on, "container.shulkerBox.more");
        check(more.size() == 1 && Integer.valueOf(2).equals(more.get(0).getArgs()[0]), "chest: expected 'and 2 more...', got " + on);
        List<Component> off = lines(helper, chest, false);
        check(keyed(off, "container.shulkerBox.itemCount").isEmpty(), "switch off: chest lists its contents");

        ItemStack barrel = parse(helper, "barrel[container_loot={loot_table:\"minecraft:chests/simple_dungeon\"}]");
        check(keyed(lines(helper, barrel, true), "container.shulkerBox.unknownContents").size() == 1, "barrel with a loot table: no '???????'");

        ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        List<Component> shulkerOn = lines(helper, shulker, true);
        check(keyed(shulkerOn, "container.shulkerBox.itemCount").size() == 5 && keyed(shulkerOn, "container.shulkerBox.more").size() == 1,
            "shulker box: expected one set of five lines and 'more', got " + shulkerOn);
        helper.succeed();
    }

    /** FIN-ITEMS-05: the wither painting (registered without an author natively) has no "Mojang" line; kebab keeps Kristoffer's. */
    @GameTest(template = T)
    public static void fui_painting_no_author(GameTestHelper helper) {
        ItemStack wither = parse(helper, "painting[entity_data={id:\"minecraft:painting\",variant:\"minecraft:wither\"}]");
        List<Component> on = lines(helper, wither, true);
        check(keyed(on, "painting.minecraft.wither.title").size() == 1, "wither painting: no title line: " + on);
        check(keyed(on, "painting.minecraft.wither.author").isEmpty(), "wither painting: still has an author line");
        check(keyed(lines(helper, wither, false), "painting.minecraft.wither.author").size() == 1, "switch off: author line missing");
        ItemStack kebab = parse(helper, "painting[entity_data={id:\"minecraft:painting\",variant:\"minecraft:kebab\"}]");
        check(keyed(lines(helper, kebab, true), "painting.minecraft.kebab.author").size() == 1, "kebab painting lost its author");
        helper.succeed();
    }
}
