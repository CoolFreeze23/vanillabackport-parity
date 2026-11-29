package com.coolfreeze23.vbparity.wild.map;

import com.coolfreeze23.vbparity.VBParity;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.MapDecorations;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * WILD-12 / WILD-13: the native 26.3 map items of the abandoned camp chests, {@code minecraft:abandoned_camp_map} and the
 * seven secret-chest maps. Natively each is a plain MapItem whose {@code map_decorations} defaults to empty; they clone
 * (#clonable_maps) but do not extend (#extendable_maps holds only filled_map). The 1.21.1 places that hard-code
 * Items.FILLED_MAP are patched for them in wild.mixin.
 * <p>
 * Registered last on the add-on's bus and only if absent; whichever item holds the id is used. Maps from the previous
 * add-on version (filled_map with custom model data 2633001-2633008) become the native items when they are loaded.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeMaps {
    /** Index i was custom model data 2633001 + i in the previous add-on version. */
    public static final List<ResourceLocation> IDS = List.of(
        id("abandoned_camp_map"),
        id("buried_ancient_city_map"),
        id("buried_trial_chambers_map"),
        id("buried_mineshaft_map"),
        id("desert_pyramid_map"),
        id("jungle_pyramid_map"),
        id("warm_ocean_ruins_map"),
        id("woodland_mansion_map")
    );
    public static final int LEGACY_MODEL_DATA = 2633001;
    public static final TagKey<Item> CLONABLE_MAPS = TagKey.create(Registries.ITEM, id("clonable_maps"));
    public static final TagKey<Item> EXTENDABLE_MAPS = TagKey.create(Registries.ITEM, id("extendable_maps"));
    @Nullable
    private static volatile Set<Item> items;

    private NativeMaps() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onRegister(RegisterEvent event) {
        event.register(Registries.ITEM, helper -> {
            for (ResourceLocation id : IDS) {
                if (BuiltInRegistries.ITEM.containsKey(id)) {
                    VBParity.LOG.info("Using the existing {} item", id);
                } else {
                    helper.register(id, new NativeMapItem(new Item.Properties().component(DataComponents.MAP_DECORATIONS, MapDecorations.EMPTY)));
                }
            }
        });
    }

    private static Set<Item> items() {
        Set<Item> set = items;
        if (set == null) {
            set = IDS.stream().map(BuiltInRegistries.ITEM::get).filter(item -> item != Items.AIR).collect(Collectors.toUnmodifiableSet());
            items = set;
        }
        return set;
    }

    public static Item item(int index) {
        return BuiltInRegistries.ITEM.get(IDS.get(index));
    }

    /** One of the native camp/secret map items (not filled_map). */
    public static boolean isNativeMap(ItemStack stack) {
        return !stack.isEmpty() && items().contains(stack.getItem());
    }

    /** Native CartographyTableMenu / CartographyTableScreen: paper only scales maps in #extendable_maps. */
    public static boolean notExtendable(ItemStack stack) {
        return isNativeMap(stack) && !stack.is(EXTENDABLE_MAPS);
    }

    /**
     * Save migration: a filled_map from the previous add-on version carrying custom model data 2633001-2633008 becomes the
     * native item. The model data goes; a secret map's item_name goes too when it is the item's own name (native secret
     * maps have no item_name override). Camp maps keep their biome name, as natively.
     */
    public static ItemStack migrate(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.FILLED_MAP)) {
            return stack;
        }
        CustomModelData modelData = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (modelData == null) {
            return stack;
        }
        int index = modelData.value() - LEGACY_MODEL_DATA;
        if (index < 0 || index >= IDS.size()) {
            return stack;
        }
        Item target = item(index);
        if (target == Items.AIR) {
            return stack;
        }
        Component ownName = Component.translatable(target.getDescriptionId());
        DataComponentPatch.Builder patch = DataComponentPatch.builder();
        for (Map.Entry<DataComponentType<?>, Optional<?>> entry : stack.getComponentsPatch().entrySet()) {
            DataComponentType<?> type = entry.getKey();
            if (type == DataComponents.CUSTOM_MODEL_DATA) {
                continue;
            }
            if (index > 0 && type == DataComponents.ITEM_NAME && entry.getValue().isPresent() && ownName.equals(entry.getValue().get())) {
                continue;
            }
            copy(patch, type, entry.getValue());
        }
        return new ItemStack(target.builtInRegistryHolder(), stack.getCount(), patch.build());
    }

    @SuppressWarnings("unchecked")
    private static <T> void copy(DataComponentPatch.Builder patch, DataComponentType<T> type, Optional<?> value) {
        if (value.isPresent()) {
            patch.set(type, (T) value.get());
        } else {
            patch.remove(type);
        }
    }
}
