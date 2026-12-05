package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fformats.FFormats;
import com.coolfreeze23.vbparity.fformats.format.ItemDefinition;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/**
 * Native ClientItemInfoLoader + the item half of ModelManager: loads every {@code items/*.json} of the resource packs,
 * asks the model bakery for the block/item models they name, and finds a stack's definition by its item_model id (or its
 * item id, the native default).
 */
public final class ItemDefinitions {
    private static final FileToIdConverter LISTER = FileToIdConverter.json("items");
    private static volatile Map<ResourceLocation, ItemDefinition> definitions = Map.of();
    private static volatile Map<ResourceLocation, BakedModel> models = Map.of();
    private static Map<ResourceLocation, ItemDefinition> pending = Map.of();

    private ItemDefinitions() {
    }

    /** Reads and decodes the definitions; returns the model ids they need. Runs on the model-loading worker. */
    static synchronized Set<ResourceLocation> load(ResourceManager manager) {
        Map<ResourceLocation, ItemDefinition> loaded = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> entry : LISTER.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = LISTER.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                JsonElement json = JsonParser.parseReader(reader);
                ItemDefinition.parse(json)
                    .resultOrPartial(error -> VBParity.LOG.warn("Failed to parse item model definition {} from pack '{}': {}", id,
                        entry.getValue().sourcePackId(), error))
                    .ifPresent(definition -> loaded.put(id, definition));
            } catch (Exception e) {
                VBParity.LOG.warn("Failed to read item model definition {} from pack '{}': {}", id, entry.getValue().sourcePackId(), e.toString());
            }
        }
        Set<ResourceLocation> needed = new LinkedHashSet<>();
        for (ItemDefinition definition : loaded.values()) {
            definition.model().collectModels(needed::add);
        }
        pending = loaded;
        if (!loaded.isEmpty()) {
            VBParity.LOG.info("Loaded {} item model definitions ({} models)", loaded.size(), needed.size());
        }
        return needed;
    }

    /** After baking: binds the baked models and publishes the definitions. */
    static synchronized void bind(Map<ModelResourceLocation, BakedModel> baked) {
        Map<ResourceLocation, BakedModel> bound = new HashMap<>();
        Map<ResourceLocation, ItemDefinition> loaded = pending;
        for (ItemDefinition definition : loaded.values()) {
            definition.model().collectModels(id -> {
                BakedModel model = baked.get(ModelResourceLocation.standalone(id));
                if (model != null) {
                    bound.put(id, model);
                }
            });
        }
        models = bound;
        definitions = loaded;
        SpecialRenderers.clear();
    }

    /** The definition id of a stack: its item_model component, else the item id. */
    public static ResourceLocation modelId(ItemStack stack) {
        ResourceLocation id = NativeComponents.get(stack, NativeComponents.ITEM_MODEL);
        return id != null ? id : BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** The stack's definition when the switch is on and a resource pack has one; else null (the 1.21.1 path). */
    @Nullable
    public static ItemDefinition find(ItemStack stack) {
        return stack.isEmpty() ? null : FFormats.lookup(definitions, modelId(stack));
    }

    public static BakedModel model(@Nullable ResourceLocation id) {
        BakedModel model = id == null ? null : models.get(id);
        return model != null ? model : Minecraft.getInstance().getModelManager().getMissingModel();
    }

    public static int count() {
        return definitions.size();
    }
}
