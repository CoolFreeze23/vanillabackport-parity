package com.coolfreeze23.vbparity.fformats;

import com.coolfreeze23.vbparity.fformats.client.EquipmentAssets;
import com.coolfreeze23.vbparity.fformats.format.Ctx;
import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import com.coolfreeze23.vbparity.fformats.format.ItemDefinition;
import com.coolfreeze23.vbparity.fformats.format.Resolved;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * FIN-RENDER-14: the current game's item definitions and equipment assets decode and resolve on 1.21.1. The bundled
 * test data is every {@code assets/minecraft/items/*.json} and {@code equipment/*.json} of 26.2; drawing is client-only.
 */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class FFormatsGameTests {
    private static final String T = "misc_platform";
    private static Map<String, JsonElement> items;
    private static final Map<String, ItemDefinition> PARSED = new HashMap<>();

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static Map<String, JsonElement> bundle(String name) {
        try (InputStream in = FFormatsGameTests.class.getResourceAsStream("/vbparity_test/fformats/" + name + ".json.gz")) {
            check(in != null, "missing test data " + name);
            JsonObject object = JsonParser.parseReader(new InputStreamReader(new GZIPInputStream(in), StandardCharsets.UTF_8)).getAsJsonObject();
            Map<String, JsonElement> map = new HashMap<>();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                map.put(entry.getKey(), entry.getValue());
            }
            return map;
        } catch (java.io.IOException e) {
            throw new GameTestAssertException("could not read test data " + name + ": " + e);
        }
    }

    private static synchronized ItemDefinition def(String name) {
        if (items == null) {
            items = bundle("items");
        }
        return PARSED.computeIfAbsent(name, n -> {
            JsonElement json = items.get(n);
            check(json != null, "no native definition " + n);
            return ItemDefinition.parse(json).getOrThrow(error -> new GameTestAssertException(n + ": " + error));
        });
    }

    private static ItemDefinition inline(String json) {
        return ItemDefinition.parse(JsonParser.parseString(json)).getOrThrow(error -> new GameTestAssertException(error));
    }

    private static Resolved resolve(GameTestHelper helper, ItemDefinition definition, ItemStack stack, ItemDisplayContext context) {
        return definition.resolve(new Ctx(stack, context, helper.getLevel(), null, 0, null));
    }

    private static List<String> models(GameTestHelper helper, String name, ItemStack stack, ItemDisplayContext context) {
        return resolve(helper, def(name), stack, context).describe();
    }

    /** Every item definition of the current game decodes (and bakes its transformations). */
    @GameTest(template = T)
    public static void fformats_native_items_parse(GameTestHelper helper) {
        Map<String, JsonElement> all = bundle("items");
        check(all.size() > 1500, "only " + all.size() + " native item definitions in the test data");
        List<String> failed = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : all.entrySet()) {
            ItemDefinition.parse(entry.getValue()).ifError(error -> failed.add(entry.getKey() + ": " + error.message()));
        }
        check(failed.isEmpty(), failed.size() + " native item definitions fail to decode, e.g. " + failed.subList(0, Math.min(5, failed.size())));
        helper.succeed();
    }

    /** Every equipment asset of the current game decodes, and the mod's built-in copies are all there. */
    @GameTest(template = T)
    public static void fformats_native_equipment_parse(GameTestHelper helper) {
        Map<String, JsonElement> all = bundle("equipment");
        List<String> failed = new ArrayList<>();
        for (Map.Entry<String, JsonElement> entry : all.entrySet()) {
            if (EquipmentAssets.parse(entry.getValue()).isEmpty()) {
                failed.add(entry.getKey());
            }
        }
        check(failed.isEmpty(), "equipment assets that fail to decode: " + failed);
        Map<ResourceLocation, EquipmentInfo> defaults = EquipmentAssets.defaults();
        check(defaults.size() == all.size(), "built-in equipment assets: " + defaults.size() + ", expected " + all.size());
        EquipmentInfo leather = defaults.get(ResourceLocation.withDefaultNamespace("leather"));
        check(leather != null && leather.getLayers(EquipmentInfo.LayerType.HUMANOID).size() == 2, "leather has no two humanoid layers");
        EquipmentInfo.Layer dyed = leather.getLayers(EquipmentInfo.LayerType.HUMANOID).get(0);
        check(dyed.color(0) == -6265536, "undyed leather colour " + dyed.color(0));
        check(dyed.color(0xFF123456) == 0xFF123456, "dyed leather colour " + dyed.color(0xFF123456));
        check(leather.getLayers(EquipmentInfo.LayerType.HUMANOID).get(1).color(0xFF123456) == -1, "the overlay is tinted");
        check(dyed.textureLocation(EquipmentInfo.LayerType.HUMANOID_LEGGINGS)
                .equals(ResourceLocation.withDefaultNamespace("textures/entity/equipment/humanoid_leggings/leather.png")),
            "texture path " + dyed.textureLocation(EquipmentInfo.LayerType.HUMANOID_LEGGINGS));
        EquipmentInfo scute = defaults.get(ResourceLocation.withDefaultNamespace("armadillo_scute"));
        check(scute != null && scute.getLayers(EquipmentInfo.LayerType.WOLF_BODY).get(1).color(0) == 0,
            "an undyed wolf armour overlay is drawn");
        helper.succeed();
    }

    /** select on display_context: the trident is a flat model in the GUI, on the ground and in frames, else the special 3D trident. */
    @GameTest(template = T)
    public static void fformats_select_display_context(GameTestHelper helper) {
        ItemStack trident = new ItemStack(Items.TRIDENT);
        List<String> gui = models(helper, "trident", trident, ItemDisplayContext.GUI);
        check(gui.equals(List.of("minecraft:item/trident")), "trident in the GUI: " + gui);
        List<String> hand = models(helper, "trident", trident, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        check(hand.size() == 1 && hand.get(0).startsWith("special:"), "trident in the hand: " + hand);
        helper.succeed();
    }

    /** select on charge_type: a crossbow loaded with an arrow or a firework rocket. */
    @GameTest(template = T)
    public static void fformats_select_charge_type(GameTestHelper helper) {
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        check(models(helper, "crossbow", crossbow, ItemDisplayContext.GUI).equals(List.of("minecraft:item/crossbow")),
            "unloaded crossbow: " + models(helper, "crossbow", crossbow, ItemDisplayContext.GUI));
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.ARROW)));
        check(models(helper, "crossbow", crossbow, ItemDisplayContext.GUI).equals(List.of("minecraft:item/crossbow_arrow")),
            "arrow crossbow: " + models(helper, "crossbow", crossbow, ItemDisplayContext.GUI));
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.of(new ItemStack(Items.FIREWORK_ROCKET)));
        check(models(helper, "crossbow", crossbow, ItemDisplayContext.GUI).equals(List.of("minecraft:item/crossbow_firework")),
            "rocket crossbow: " + models(helper, "crossbow", crossbow, ItemDisplayContext.GUI));
        helper.succeed();
    }

    /** condition broken: an elytra one use from breaking shows the broken model. */
    @GameTest(template = T)
    public static void fformats_condition_broken(GameTestHelper helper) {
        ItemStack elytra = new ItemStack(Items.ELYTRA);
        check(models(helper, "elytra", elytra, ItemDisplayContext.GUI).equals(List.of("minecraft:item/elytra")), "new elytra");
        elytra.setDamageValue(elytra.getMaxDamage() - 1);
        check(models(helper, "elytra", elytra, ItemDisplayContext.GUI).equals(List.of("minecraft:item/elytra_broken")), "broken elytra");
        helper.succeed();
    }

    /** The dye tint source: the leather default colour when undyed, the dye colour (opaque) when dyed. */
    @GameTest(template = T)
    public static void fformats_tint_dye(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.LEATHER_HELMET);
        Resolved plain = resolve(helper, def("leather_helmet"), helmet, ItemDisplayContext.GUI);
        check(plain.layers.size() == 1 && plain.layers.get(0).tints().length == 1, "leather helmet layers " + plain.describe());
        check(plain.layers.get(0).tints()[0] == -6265536, "undyed tint " + Integer.toHexString(plain.layers.get(0).tints()[0]));
        helmet.set(DataComponents.DYED_COLOR, new DyedItemColor(0x123456, true));
        Resolved dyed = resolve(helper, def("leather_helmet"), helmet, ItemDisplayContext.GUI);
        check(dyed.layers.get(0).tints()[0] == FastColor.ARGB32.opaque(0x123456), "dyed tint " + Integer.toHexString(dyed.layers.get(0).tints()[0]));
        helper.succeed();
    }

    /** range_dispatch on time: the overworld clock picks one of the clock frames. */
    @GameTest(template = T)
    public static void fformats_range_dispatch_clock(GameTestHelper helper) {
        List<String> clock = models(helper, "clock", new ItemStack(Items.CLOCK), ItemDisplayContext.GUI);
        check(clock.size() == 1 && clock.get(0).startsWith("minecraft:item/clock_"), "clock: " + clock);
        helper.succeed();
    }

    /** custom_model_data: 1.21.1's int is the current game's float 0 (as the game's own upgrade of old items). */
    @GameTest(template = T)
    public static void fformats_custom_model_data(GameTestHelper helper) {
        ItemDefinition definition = inline("""
            {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:custom_model_data",
              "fallback": {"type": "minecraft:model", "model": "minecraft:item/stick"},
              "entries": [{"threshold": 3, "model": {"type": "minecraft:model", "model": "minecraft:item/blaze_rod"}},
                          {"threshold": 7, "model": {"type": "minecraft:model", "model": "minecraft:item/breeze_rod"}}]}}""");
        ItemStack stick = new ItemStack(Items.STICK);
        check(resolve(helper, definition, stick, ItemDisplayContext.GUI).describe().equals(List.of("minecraft:item/stick")), "no data");
        stick.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(5));
        check(resolve(helper, definition, stick, ItemDisplayContext.GUI).describe().equals(List.of("minecraft:item/blaze_rod")), "data 5");
        stick.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(9));
        check(resolve(helper, definition, stick, ItemDisplayContext.GUI).describe().equals(List.of("minecraft:item/breeze_rod")), "data 9");
        helper.succeed();
    }

    /** Composite and the on_shelf display context (the shelf's own context on 1.21.1) decode and resolve. */
    @GameTest(template = T)
    public static void fformats_composite_on_shelf(GameTestHelper helper) {
        ItemDefinition definition = inline("""
            {"model": {"type": "minecraft:composite", "models": [
              {"type": "minecraft:model", "model": "minecraft:item/stick"},
              {"type": "minecraft:select", "property": "minecraft:display_context",
               "cases": [{"when": ["on_shelf", "gui"], "model": {"type": "minecraft:model", "model": "minecraft:item/apple"}}],
               "fallback": {"type": "minecraft:empty"}}]},
             "hand_animation_on_swap": false, "swap_animation_scale": 2.5}""");
        check(!definition.properties().handAnimationOnSwap() && definition.properties().swapAnimationScale() == 2.5F, "properties");
        ItemStack stick = new ItemStack(Items.STICK);
        List<String> gui = resolve(helper, definition, stick, ItemDisplayContext.GUI).describe();
        check(gui.equals(List.of("minecraft:item/stick", "minecraft:item/apple")), "composite in the GUI: " + gui);
        List<String> ground = resolve(helper, definition, stick, ItemDisplayContext.GROUND).describe();
        check(ground.equals(List.of("minecraft:item/stick")), "composite on the ground: " + ground);
        helper.succeed();
    }

    /** The switch: definitions and equipment assets of resource packs are used only while native_item_model_definitions is on. */
    @GameTest(template = T)
    public static void fformats_switch_gates_packs(GameTestHelper helper) {
        ResourceLocation id = ResourceLocation.withDefaultNamespace("trident");
        check(FFormats.lookup(Map.of(id, def("trident")), id) != null, "a loaded definition is not used (native_item_model_definitions off?)");
        check(FFormats.lookup(Map.of(id, def("trident")), ResourceLocation.withDefaultNamespace("stick")) == null, "a missing definition is found");
        helper.succeed();
    }
}
