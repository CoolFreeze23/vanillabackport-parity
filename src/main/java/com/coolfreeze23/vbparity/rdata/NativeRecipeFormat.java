package com.coolfreeze23.vbparity.rdata;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.Map;
import java.util.Set;

/**
 * DATA-R01 (a): native (26.x) recipe JSON → the 1.21.1 syntax, so native datapack recipes load. Ingredients written
 * as an id string ({@code "minecraft:stone"}), a tag string ({@code "#minecraft:planks"}) or a list of those become the
 * 1.21.1 {@code {"item": …}} / {@code {"tag": …}} objects; a {@code smithing_transform} without {@code template} or
 * {@code addition} gets {@code []}, the 1.21.1 empty ingredient, which only an empty slot matches (native: absent).
 * 1.21.1-syntax recipes are returned unchanged. The input is never modified.
 */
public final class NativeRecipeFormat {
    private static final Set<String> COOKING_OR_CUTTING = Set.of(
        "minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking", "minecraft:stonecutting");

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    /** The data-driven fields of native special recipes with vanilla's values (1.21.1 hard-codes exactly these). */
    private static final Map<String, JsonObject> SPECIAL_DEFAULTS = Map.of(
        "minecraft:crafting_special_bookcloning", defaults("{\"material\":\"#minecraft:book_cloning_target\",\"result\":{\"id\":\"minecraft:written_book\"},\"source\":\"minecraft:written_book\"}"),
        "minecraft:crafting_special_firework_rocket", defaults("{\"fuel\":\"minecraft:gunpowder\",\"result\":{\"count\":3,\"id\":\"minecraft:firework_rocket\"},\"shell\":\"minecraft:paper\",\"star\":\"minecraft:firework_star\"}"),
        "minecraft:crafting_special_firework_star", defaults("{\"dye\":\"#minecraft:dyes\",\"fuel\":\"minecraft:gunpowder\",\"result\":{\"id\":\"minecraft:firework_star\"},\"shapes\":{\"burst\":\"minecraft:feather\",\"creeper\":\"#minecraft:skulls\",\"large_ball\":\"minecraft:fire_charge\",\"star\":\"minecraft:gold_nugget\"},\"trail\":\"minecraft:diamond\",\"twinkle\":\"minecraft:glowstone_dust\"}"),
        "minecraft:crafting_special_firework_star_fade", defaults("{\"dye\":\"#minecraft:dyes\",\"result\":{\"id\":\"minecraft:firework_star\"},\"target\":\"minecraft:firework_star\"}"),
        "minecraft:crafting_decorated_pot", defaults("{\"back\":\"#minecraft:decorated_pot_ingredients\",\"front\":\"#minecraft:decorated_pot_ingredients\",\"left\":\"#minecraft:decorated_pot_ingredients\",\"result\":{\"id\":\"minecraft:decorated_pot\"},\"right\":\"#minecraft:decorated_pot_ingredients\"}"),
        "minecraft:crafting_special_shielddecoration", defaults("{\"banner\":\"#minecraft:banners\",\"result\":{\"id\":\"minecraft:shield\"},\"target\":\"minecraft:shield\"}"),
        "minecraft:crafting_special_mapextending", defaults("{\"map\":\"minecraft:filled_map\",\"material\":\"minecraft:paper\",\"result\":{\"id\":\"minecraft:filled_map\"}}"));

    private NativeRecipeFormat() {
    }

    private static JsonObject defaults(String json) {
        return com.google.gson.JsonParser.parseString(json).getAsJsonObject();
    }

    /**
     * DATA-R01 (c): a native special recipe's data-driven fields. With vanilla's values the 1.21.1 special recipe is the
     * same recipe; other values cannot be expressed by the hard-coded 1.21.1 class and are reported.
     */
    private static void checkSpecialFields(String type, JsonObject json) {
        JsonObject defaults = SPECIAL_DEFAULTS.get(type);
        if (defaults == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> field : defaults.entrySet()) {
            JsonElement value = json.get(field.getKey());
            if (value != null && !value.equals(field.getValue())) {
                LOGGER.warn("Native special recipe of type {} sets {} to {}; this game uses the vanilla value {}", type, field.getKey(), value, field.getValue());
            }
        }
    }

    public static JsonElement rewrite(JsonElement element) {
        if (!(element instanceof JsonObject json) || !json.has("type") || !json.get("type").isJsonPrimitive()) {
            return element;
        }
        String type = json.get("type").getAsString();
        if (!type.contains(":")) {
            type = "minecraft:" + type;
        }
        JsonElement special = com.coolfreeze23.vbparity.ldata.recipe.NativeSpecialRecipeFormat.route(type, json);
        if (special != null) {
            return special;
        }
        checkSpecialFields(type, json);
        JsonObject out = json.deepCopy();
        switch (type) {
            case "minecraft:crafting_shaped" -> {
                if (out.get("key") instanceof JsonObject key) {
                    for (Map.Entry<String, JsonElement> entry : key.entrySet()) {
                        entry.setValue(ingredient(entry.getValue()));
                    }
                }
            }
            case "minecraft:crafting_shapeless" -> {
                if (out.get("ingredients") instanceof JsonArray list) {
                    for (int i = 0; i < list.size(); i++) {
                        list.set(i, ingredient(list.get(i)));
                    }
                }
            }
            case "minecraft:smithing_transform", "minecraft:smithing_trim" -> {
                field(out, "template");
                field(out, "base");
                field(out, "addition");
                if (type.equals("minecraft:smithing_transform")) {
                    if (!out.has("template")) {
                        out.add("template", new JsonArray());
                    }
                    if (!out.has("addition")) {
                        out.add("addition", new JsonArray());
                    }
                }
            }
            case "minecraft:crafting_transmute" -> {
                field(out, "input");
                field(out, "material");
            }
            case "minecraft:crafting_dye" -> {
                field(out, "target");
                field(out, "dye");
            }
            case "minecraft:crafting_imbue" -> {
                field(out, "source");
                field(out, "material");
            }
            default -> {
                if (COOKING_OR_CUTTING.contains(type)) {
                    field(out, "ingredient");
                } else {
                    return element;
                }
            }
        }
        return out.equals(json) ? element : out;
    }

    private static void field(JsonObject json, String name) {
        if (json.has(name)) {
            json.add(name, ingredient(json.get(name)));
        }
    }

    /** One native ingredient → 1.21.1 syntax; objects (1.21.1 or NeoForge custom ingredients) stay as they are. */
    public static JsonElement ingredient(JsonElement value) {
        if (value instanceof JsonPrimitive primitive && primitive.isString()) {
            String id = primitive.getAsString();
            JsonObject object = new JsonObject();
            if (id.startsWith("#")) {
                object.addProperty("tag", id.substring(1));
            } else {
                object.addProperty("item", id);
            }
            return object;
        }
        if (value instanceof JsonArray array) {
            JsonArray out = new JsonArray();
            for (JsonElement element : array) {
                out.add(element.isJsonPrimitive() ? ingredient(element) : element);
            }
            return out;
        }
        return value;
    }
}
