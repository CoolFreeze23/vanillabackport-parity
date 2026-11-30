package com.coolfreeze23.vbparity.rdata;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

/**
 * DATA-F05: native (26.x) configured-feature JSON → the 1.21.1 fields. Native tree configs replace
 * {@code dirt_provider} + {@code force_dirt} with {@code below_trunk_provider}, placed (when it gives a block) in place
 * of the block under the trunk: that is 1.21.1's forced dirt provider. Native-only fields of the other configs
 * (huge mushroom {@code can_place_on}, lake predicates, large dripstone {@code replaceable_blocks}, root system level
 * tests) hold vanilla's hard-coded values in vanilla data and are ignored by the 1.21.1 codecs, so they need no rewrite.
 * 1.21.1 JSON is returned unchanged.
 */
public final class NativeWorldgenFormat {
    private NativeWorldgenFormat() {
    }

    public static JsonElement rewriteConfiguredFeature(JsonElement element) {
        if (!(element instanceof JsonObject json) || !(json.get("config") instanceof JsonObject config) || !json.has("type")) {
            return element;
        }
        String type = json.get("type").getAsString();
        if (!type.contains(":")) {
            type = "minecraft:" + type;
        }
        if (type.equals("minecraft:tree") && config.has("below_trunk_provider") && !config.has("dirt_provider")) {
            JsonObject out = json.deepCopy();
            JsonObject c = out.getAsJsonObject("config");
            c.add("dirt_provider", c.remove("below_trunk_provider"));
            c.add("force_dirt", new JsonPrimitive(true));
            return out;
        }
        return element;
    }
}
