package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.fformats.FFormats;
import com.coolfreeze23.vbparity.fformats.format.EquipmentInfo;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/**
 * Native EquipmentAssetManager: the {@code equipment/*.json} assets of the resource packs, plus the current game's own
 * assets (shipped with this mod) as the defaults a pack without equipment JSON relies on. A layer type of an asset is only
 * used when every texture it names exists in the loaded resources (a 26.2 pack's {@code textures/entity/equipment/...});
 * otherwise the 1.21.1 armour textures keep drawing, as before.
 */
public final class EquipmentAssets {
    private static final FileToIdConverter LISTER = FileToIdConverter.json("equipment");
    private static final String DEFAULTS = "/vbparity_fformats/";
    private static volatile Map<ResourceLocation, Map<EquipmentInfo.LayerType, List<EquipmentInfo.Layer>>> usable = Map.of();

    private EquipmentAssets() {
    }

    static void reload(ResourceManager manager) {
        Map<ResourceLocation, EquipmentInfo> assets = new HashMap<>(defaults());
        for (Map.Entry<ResourceLocation, Resource> entry : LISTER.listMatchingResources(manager).entrySet()) {
            ResourceLocation id = LISTER.fileToId(entry.getKey());
            try (Reader reader = entry.getValue().openAsReader()) {
                Optional<EquipmentInfo> info = parse(JsonParser.parseReader(reader));
                if (info.isPresent()) {
                    assets.put(id, info.get());
                } else if (!id.getPath().contains("/")) {
                    // sub-folders hold other formats (VanillaBackport's equipment/ghast); only top-level files are assets
                    VBParity.LOG.warn("Failed to parse equipment asset {} from pack '{}'", id, entry.getValue().sourcePackId());
                }
            } catch (Exception e) {
                VBParity.LOG.warn("Failed to read equipment asset {}: {}", id, e.toString());
            }
        }
        Map<ResourceLocation, Map<EquipmentInfo.LayerType, List<EquipmentInfo.Layer>>> result = new HashMap<>();
        Map<ResourceLocation, Boolean> present = new HashMap<>();
        for (Map.Entry<ResourceLocation, EquipmentInfo> asset : assets.entrySet()) {
            Map<EquipmentInfo.LayerType, List<EquipmentInfo.Layer>> types = new EnumMap<>(EquipmentInfo.LayerType.class);
            for (Map.Entry<EquipmentInfo.LayerType, List<EquipmentInfo.Layer>> type : asset.getValue().layers().entrySet()) {
                boolean all = true;
                for (EquipmentInfo.Layer layer : type.getValue()) {
                    ResourceLocation texture = layer.textureLocation(type.getKey());
                    all &= present.computeIfAbsent(texture, t -> manager.getResource(t).isPresent());
                }
                if (all) {
                    types.put(type.getKey(), List.copyOf(type.getValue()));
                }
            }
            if (!types.isEmpty()) {
                result.put(asset.getKey(), types);
            }
        }
        usable = result;
    }

    public static Optional<EquipmentInfo> parse(JsonElement json) {
        return EquipmentInfo.CODEC.parse(JsonOps.INSTANCE, json).result();
    }

    /** The current game's equipment assets bundled with the mod: {@code minecraft:<name>}. */
    public static Map<ResourceLocation, EquipmentInfo> defaults() {
        Map<ResourceLocation, EquipmentInfo> map = new HashMap<>();
        try (InputStream index = EquipmentAssets.class.getResourceAsStream(DEFAULTS + "equipment.txt")) {
            if (index == null) {
                return map;
            }
            List<String> names = new BufferedReader(new InputStreamReader(index, StandardCharsets.UTF_8)).lines()
                .map(String::trim).filter(s -> !s.isEmpty()).toList();
            for (String name : names) {
                try (InputStream in = EquipmentAssets.class.getResourceAsStream(DEFAULTS + "equipment/" + name + ".json")) {
                    if (in != null) {
                        parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
                            .ifPresent(info -> map.put(ResourceLocation.withDefaultNamespace(name), info));
                    }
                }
            }
        } catch (Exception e) {
            VBParity.LOG.warn("Failed to read the built-in equipment assets: {}", e.toString());
        }
        return map;
    }

    /** The stack's equipment asset id (equippable asset_id), or null. */
    @Nullable
    public static ResourceLocation assetId(ItemStack stack) {
        Equippable equippable = NativeComponents.get(stack, NativeComponents.EQUIPPABLE);
        if (equippable != null && equippable.assetId().isPresent()) {
            return equippable.assetId().get();
        }
        // VanillaBackport's harnesses carry no equippable: the current game's harness assets are <color>_harness
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return item.getPath().endsWith("_harness") ? ResourceLocation.withDefaultNamespace(item.getPath()) : null;
    }

    /** The layers to draw for the asset and layer type, or null when the 1.21.1 textures stay (switch off, no usable asset). */
    @Nullable
    public static List<EquipmentInfo.Layer> layers(@Nullable ResourceLocation asset, EquipmentInfo.LayerType type) {
        Map<EquipmentInfo.LayerType, List<EquipmentInfo.Layer>> types = FFormats.lookup(usable, asset);
        return types == null ? null : types.get(type);
    }

    @Nullable
    public static List<EquipmentInfo.Layer> layers(ItemStack stack, EquipmentInfo.LayerType type) {
        return stack.isEmpty() ? null : layers(assetId(stack), type);
    }

    /** Native DyedItemColor.getOrDefault(stack, 0): opaque dye colour, 0 when undyed. */
    public static int dye(ItemStack stack) {
        net.minecraft.world.item.component.DyedItemColor dyed = stack.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        return dyed != null ? net.minecraft.util.FastColor.ARGB32.opaque(dyed.rgb()) : 0;
    }
}
