package com.coolfreeze23.vbparity.ldata.recipe;

import com.coolfreeze23.vbparity.rdata.NativeRecipeFormat;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-R01 (c): a native-format special recipe file (one that carries its data fields, at least {@code result}) is
 * rewritten to the matching port serializer of {@link NativeSpecialRecipes}, with its ingredients in the 1.21.1 syntax.
 * A 1.21.1-format file ({@code {"type": …, "category": …}} only) keeps the 1.21.1 class.
 */
public final class NativeSpecialRecipeFormat {
    private NativeSpecialRecipeFormat() {
    }

    /** The rewritten recipe, or null when the file is not a native-format special recipe (or the switch is off). */
    @Nullable
    public static JsonElement route(String type, JsonObject json) {
        ResourceLocation port = NativeSpecialRecipes.ROUTES.get(type);
        if (port == null || !json.has("result") || !ParityConfig.on(ParityConfig.NATIVE_SPECIAL_RECIPE_FIELDS)) {
            return null;
        }
        JsonObject out = json.deepCopy();
        out.addProperty("type", port.toString());
        List<String> fields = NativeSpecialRecipes.INGREDIENT_FIELDS.get(type);
        for (String name : fields) {
            if (out.has(name)) {
                out.add(name, NativeRecipeFormat.ingredient(out.get(name)));
            }
        }
        if (out.get("shapes") instanceof JsonObject shapes) {
            for (Map.Entry<String, JsonElement> entry : shapes.entrySet()) {
                entry.setValue(NativeRecipeFormat.ingredient(entry.getValue()));
            }
        }
        return out;
    }
}
