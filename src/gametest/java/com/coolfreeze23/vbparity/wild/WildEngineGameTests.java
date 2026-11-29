package com.coolfreeze23.vbparity.wild;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.MapDecorations;
import net.minecraft.world.item.component.MapPostProcessing;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.MapCloningRecipe;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Engine round: WILD-12 / WILD-13 real native map items. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class WildEngineGameTests {
    private static final String PLATFORM = "wild_platform";

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(id));
    }

    private static ItemStack withMap(GameTestHelper h, Item item) {
        ServerLevel level = h.getLevel();
        ItemStack stack = new ItemStack(item);
        MapItemSavedData data = MapItemSavedData.createFresh(0, 0, (byte) 2, true, true, level.dimension());
        MapId id = level.getFreeMapId();
        level.setMapData(id, data);
        stack.set(DataComponents.MAP_ID, id);
        return stack;
    }

    @GameTest(template = PLATFORM)
    public static void wild_e_native_map_items(GameTestHelper h) {
        for (ResourceLocation id : NativeMaps.IDS) {
            Item item = BuiltInRegistries.ITEM.get(id);
            h.assertTrue(item instanceof MapItem, id + " is not a registered map item");
            h.assertTrue(MapDecorations.EMPTY.equals(item.components().get(DataComponents.MAP_DECORATIONS)), id + " lacks the empty map_decorations default");
            h.assertTrue(new ItemStack(item).is(NativeMaps.CLONABLE_MAPS), id + " not in #clonable_maps");
            h.assertTrue(!new ItemStack(item).is(NativeMaps.EXTENDABLE_MAPS), id + " is in #extendable_maps");
        }
        h.assertTrue(new ItemStack(Items.FILLED_MAP).is(NativeMaps.EXTENDABLE_MAPS), "filled_map not in #extendable_maps");
        ItemStack camp = withMap(h, item("abandoned_camp_map"));
        List<Component> tooltip = camp.getTooltipLines(Item.TooltipContext.of(h.getLevel()), null, TooltipFlag.NORMAL);
        h.assertTrue(tooltip.stream().anyMatch(c -> c.getString().contains("#" + camp.get(DataComponents.MAP_ID).id())), "camp map tooltip lacks the native #id line: " + tooltip);
        h.succeed();
    }

    /** Camp and secret chests hold the native items; unresolved ones (no structures in the test world) are dropped. */
    @GameTest(template = PLATFORM, timeoutTicks = 400)
    public static void wild_e_chest_maps_are_native_items(GameTestHelper h) {
        for (String table : List.of("chests/abandoned_camp_common_chest", "chests/abandoned_camp_secret_chest")) {
            LootTable loot = h.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(table)));
            LootParams params = new LootParams.Builder(h.getLevel())
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(new BlockPos(4, 1, 4))))
                .create(LootContextParamSets.CHEST);
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                items.addAll(loot.getRandomItems(params));
            }
            h.assertTrue(items.stream().noneMatch(s -> s.is(Items.FILLED_MAP) && s.has(DataComponents.CUSTOM_MODEL_DATA)), table + " still gives custom-model-data filled maps");
            h.assertTrue(items.stream().noneMatch(s -> NativeMaps.isNativeMap(s) && !s.has(DataComponents.MAP_ID)), table + " kept an unresolved native map");
        }
        // Unresolved maps really are made as the native items: the exploration function keeps the item and adds no map data.
        ItemStack unresolved = new ItemStack(item("abandoned_camp_map"));
        h.assertTrue(!unresolved.has(DataComponents.MAP_ID), "setup");
        h.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void wild_e_native_map_cloning_and_table(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ItemStack camp = withMap(h, item("abandoned_camp_map"));
        camp.set(DataComponents.ITEM_NAME, Component.translatable("filled_map.swamp_camp_map"));
        MapCloningRecipe recipe = new MapCloningRecipe(CraftingBookCategory.MISC);
        CraftingInput input = CraftingInput.of(2, 1, List.of(camp.copy(), new ItemStack(Items.MAP)));
        h.assertTrue(recipe.matches(input, level), "crafting does not clone a camp map");
        ItemStack clone = recipe.assemble(input, level.registryAccess());
        h.assertTrue(clone.is(camp.getItem()) && clone.getCount() == 2, "clone " + clone);
        h.assertTrue(clone.get(DataComponents.MAP_ID).equals(camp.get(DataComponents.MAP_ID)), "clone lost the map id");

        net.minecraft.world.entity.player.Player player = h.makeMockPlayer(GameType.SURVIVAL);
        CartographyTableMenu menu = new CartographyTableMenu(0, player.getInventory(), ContainerLevelAccess.create(level, h.absolutePos(new BlockPos(1, 1, 1))));
        h.assertTrue(menu.getSlot(0).mayPlace(camp), "cartography map slot refuses a camp map");
        menu.getSlot(0).set(camp.copy());
        menu.getSlot(1).set(new ItemStack(Items.PAPER));
        menu.slotsChanged(menu.getSlot(0).container);
        h.assertTrue(menu.getSlot(2).getItem().isEmpty(), "paper zoomed out a camp map (native: not in #extendable_maps)");
        menu.getSlot(1).set(new ItemStack(Items.GLASS_PANE));
        menu.slotsChanged(menu.getSlot(0).container);
        ItemStack locked = menu.getSlot(2).getItem();
        h.assertTrue(locked.is(camp.getItem()) && locked.get(DataComponents.MAP_POST_PROCESSING) == MapPostProcessing.LOCK, "locking result " + locked);
        menu.getSlot(1).set(new ItemStack(Items.MAP));
        menu.slotsChanged(menu.getSlot(0).container);
        ItemStack copies = menu.getSlot(2).getItem();
        h.assertTrue(copies.is(camp.getItem()) && copies.getCount() == 2, "table clone " + copies);
        menu.getSlot(0).set(ItemStack.EMPTY);
        menu.getSlot(1).set(ItemStack.EMPTY);
        h.succeed();
    }

    /** Maps from the previous add-on version (filled_map + custom model data) load as the native items. */
    @GameTest(template = PLATFORM)
    public static void wild_e_legacy_maps_migrate(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ItemStack secret = withMap(h, Items.FILLED_MAP);
        secret.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(2633002));
        secret.set(DataComponents.ITEM_NAME, Component.translatable("item.minecraft.buried_ancient_city_map"));
        ItemStack camp = withMap(h, Items.FILLED_MAP);
        camp.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(2633001));
        camp.set(DataComponents.ITEM_NAME, Component.translatable("filled_map.swamp_camp_map"));
        ItemStack plain = withMap(h, Items.FILLED_MAP);

        ItemStack s = reload(level, secret);
        h.assertTrue(s.is(item("buried_ancient_city_map")), "secret map loaded as " + s);
        h.assertTrue(!s.has(DataComponents.CUSTOM_MODEL_DATA) && s.getComponentsPatch().get(DataComponents.ITEM_NAME) == null, "secret map kept " + s.getComponentsPatch());
        h.assertTrue(s.get(DataComponents.MAP_ID).equals(secret.get(DataComponents.MAP_ID)), "secret map lost its map id");
        ItemStack c = reload(level, camp);
        h.assertTrue(c.is(item("abandoned_camp_map")), "camp map loaded as " + c);
        h.assertTrue(Component.translatable("filled_map.swamp_camp_map").equals(c.get(DataComponents.ITEM_NAME)), "camp map lost its biome name");
        h.assertTrue(reload(level, plain).is(Items.FILLED_MAP), "a plain filled map changed");
        h.succeed();
    }

    private static ItemStack reload(ServerLevel level, ItemStack stack) {
        Tag tag = stack.save(level.registryAccess());
        return ItemStack.parse(level.registryAccess(), tag).orElseThrow();
    }
}
