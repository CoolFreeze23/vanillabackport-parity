package com.coolfreeze23.vbparity.player;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Map;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Registration and startup parts of the vanilla-player slice:
 * <ul>
 *   <li>VP-IP05 / VP-EN11 (native_rarity): the 81 shared items whose rarity changed (enchanted book RARE, elytra EPIC, ...).</li>
 *   <li>VP-IP03 (native_ominous_bottle_food): the ominous bottle has no food component (foxes no longer drink it).</li>
 *   <li>VP-IC02: the {@code minecraft:crafting_dye} and {@code minecraft:crafting_imbue} recipe serializers.</li>
 *   <li>VP-TW16: the {@code minecraft:killed_by_arrow} trigger, VP-EN10: {@code minecraft:exponent} and
 *   {@code minecraft:exponential}, all registered only when absent.</li>
 *   <li>Built-in data packs {@code native_player_data} (Soul Speed gate, tag-based tool and dye recipes and unlocks) and
 *   {@code native_recipe_book_specials} (the five special recipes as recipe-book recipes).</li>
 * </ul>
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class PlayerParity {
    public static final ResourceLocation KILLED_BY_ARROW_ID = ResourceLocation.withDefaultNamespace("killed_by_arrow");
    @Nullable
    private static KilledByArrowTrigger killedByArrow;

    /** Item id -> native rarity, for every shared item whose rarity differs from 1.21.1. */
    private static final Map<String, Rarity> NATIVE_RARITY = Map.ofEntries(
        Map.entry("angler_pottery_sherd", Rarity.UNCOMMON), Map.entry("archer_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("arms_up_pottery_sherd", Rarity.UNCOMMON), Map.entry("blade_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("bolt_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("brewer_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("burn_pottery_sherd", Rarity.UNCOMMON), Map.entry("chainmail_boots", Rarity.UNCOMMON),
        Map.entry("chainmail_chestplate", Rarity.UNCOMMON), Map.entry("chainmail_helmet", Rarity.UNCOMMON),
        Map.entry("chainmail_leggings", Rarity.UNCOMMON), Map.entry("coast_armor_trim_smithing_template", Rarity.UNCOMMON),
        Map.entry("conduit", Rarity.UNCOMMON), Map.entry("danger_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("disc_fragment_5", Rarity.UNCOMMON), Map.entry("dragon_head", Rarity.EPIC),
        Map.entry("dune_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("echo_shard", Rarity.UNCOMMON),
        Map.entry("elytra", Rarity.EPIC), Map.entry("enchanted_book", Rarity.RARE),
        Map.entry("enchanted_golden_apple", Rarity.RARE), Map.entry("end_crystal", Rarity.COMMON),
        Map.entry("explorer_pottery_sherd", Rarity.UNCOMMON), Map.entry("eye_armor_trim_smithing_template", Rarity.RARE),
        Map.entry("flow_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("flow_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("friend_pottery_sherd", Rarity.UNCOMMON), Map.entry("goat_horn", Rarity.UNCOMMON),
        Map.entry("golden_apple", Rarity.COMMON), Map.entry("guster_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("heart_pottery_sherd", Rarity.UNCOMMON), Map.entry("heartbreak_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("host_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("howl_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("miner_pottery_sherd", Rarity.UNCOMMON), Map.entry("mojang_banner_pattern", Rarity.RARE),
        Map.entry("mourner_pottery_sherd", Rarity.UNCOMMON), Map.entry("music_disc_11", Rarity.UNCOMMON),
        Map.entry("music_disc_13", Rarity.UNCOMMON), Map.entry("music_disc_5", Rarity.UNCOMMON),
        Map.entry("music_disc_blocks", Rarity.UNCOMMON), Map.entry("music_disc_cat", Rarity.UNCOMMON),
        Map.entry("music_disc_chirp", Rarity.UNCOMMON), Map.entry("music_disc_creator_music_box", Rarity.UNCOMMON),
        Map.entry("music_disc_far", Rarity.UNCOMMON), Map.entry("music_disc_mall", Rarity.UNCOMMON),
        Map.entry("music_disc_mellohi", Rarity.UNCOMMON), Map.entry("music_disc_precipice", Rarity.UNCOMMON),
        Map.entry("music_disc_relic", Rarity.UNCOMMON), Map.entry("music_disc_stal", Rarity.UNCOMMON),
        Map.entry("music_disc_strad", Rarity.UNCOMMON), Map.entry("music_disc_wait", Rarity.UNCOMMON),
        Map.entry("music_disc_ward", Rarity.UNCOMMON), Map.entry("nautilus_shell", Rarity.UNCOMMON),
        Map.entry("nether_star", Rarity.RARE), Map.entry("netherite_upgrade_smithing_template", Rarity.UNCOMMON),
        Map.entry("ominous_bottle", Rarity.UNCOMMON), Map.entry("plenty_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("prize_pottery_sherd", Rarity.UNCOMMON), Map.entry("raiser_armor_trim_smithing_template", Rarity.UNCOMMON),
        Map.entry("recovery_compass", Rarity.UNCOMMON), Map.entry("rib_armor_trim_smithing_template", Rarity.UNCOMMON),
        Map.entry("scrape_pottery_sherd", Rarity.UNCOMMON), Map.entry("sentry_armor_trim_smithing_template", Rarity.UNCOMMON),
        Map.entry("shaper_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("sheaf_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("shelter_pottery_sherd", Rarity.UNCOMMON), Map.entry("silence_armor_trim_smithing_template", Rarity.EPIC),
        Map.entry("skull_banner_pattern", Rarity.RARE), Map.entry("skull_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("sniffer_egg", Rarity.UNCOMMON), Map.entry("snort_pottery_sherd", Rarity.UNCOMMON),
        Map.entry("snout_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("spire_armor_trim_smithing_template", Rarity.RARE),
        Map.entry("tide_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("trident", Rarity.RARE),
        Map.entry("vex_armor_trim_smithing_template", Rarity.RARE), Map.entry("ward_armor_trim_smithing_template", Rarity.RARE),
        Map.entry("wayfinder_armor_trim_smithing_template", Rarity.UNCOMMON), Map.entry("wild_armor_trim_smithing_template", Rarity.UNCOMMON),
        Map.entry("wither_skeleton_skull", Rarity.RARE));

    private PlayerParity() {
    }

    public static Map<String, Rarity> nativeRarities() {
        return NATIVE_RARITY;
    }

    /** The killed_by_arrow trigger, whichever registration won (ours or another mod's of the same id). */
    @Nullable
    public static KilledByArrowTrigger killedByArrow() {
        if (killedByArrow == null && BuiltInRegistries.TRIGGER_TYPES.get(KILLED_BY_ARROW_ID) instanceof KilledByArrowTrigger t) {
            killedByArrow = t;
        }
        return killedByArrow;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void register(RegisterEvent event) {
        event.register(Registries.TRIGGER_TYPE, helper -> {
            if (!BuiltInRegistries.TRIGGER_TYPES.containsKey(KILLED_BY_ARROW_ID)) {
                KilledByArrowTrigger trigger = new KilledByArrowTrigger();
                helper.register(KILLED_BY_ARROW_ID, (CriterionTrigger<?>) trigger);
                killedByArrow = trigger;
            }
        });
        event.register(Registries.RECIPE_SERIALIZER, helper -> {
            ResourceLocation dye = ResourceLocation.withDefaultNamespace("crafting_dye");
            if (!BuiltInRegistries.RECIPE_SERIALIZER.containsKey(dye)) {
                helper.register(dye, NativeCraftingRecipes.Dye.SERIALIZER);
            }
            ResourceLocation imbue = ResourceLocation.withDefaultNamespace("crafting_imbue");
            if (!BuiltInRegistries.RECIPE_SERIALIZER.containsKey(imbue)) {
                helper.register(imbue, NativeCraftingRecipes.Imbue.SERIALIZER);
            }
        });
        event.register(Registries.ENCHANTMENT_LEVEL_BASED_VALUE_TYPE, helper -> {
            ResourceLocation id = ResourceLocation.withDefaultNamespace("exponent");
            if (!BuiltInRegistries.ENCHANTMENT_LEVEL_BASED_VALUE_TYPE.containsKey(id)) {
                helper.register(id, NativeEnchantmentTypes.Exponent.CODEC);
            }
        });
        event.register(Registries.ENCHANTMENT_VALUE_EFFECT_TYPE, helper -> {
            ResourceLocation id = ResourceLocation.withDefaultNamespace("exponential");
            if (!BuiltInRegistries.ENCHANTMENT_VALUE_EFFECT_TYPE.containsKey(id)) {
                helper.register(id, NativeEnchantmentTypes.ScaleExponentially.CODEC);
            }
        });
    }

    @SubscribeEvent
    public static void modifyComponents(ModifyDefaultComponentsEvent event) {
        if (ParityConfig.on(ParityConfig.NATIVE_RARITY)) {
            NATIVE_RARITY.forEach((id, rarity) -> {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(id));
                if (item != Items.AIR) {
                    event.modify(item, builder -> builder.set(DataComponents.RARITY, rarity));
                }
            });
        }
        if (ParityConfig.on(ParityConfig.NATIVE_OMINOUS_BOTTLE_FOOD)) {
            event.modify(Items.OMINOUS_BOTTLE, builder -> builder.remove(DataComponents.FOOD));
        }
    }

    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        addPack(event, "native_player_data", ParityConfig.NATIVE_PLAYER_DATA);
        addPack(event, "native_recipe_book_specials", ParityConfig.NATIVE_RECIPE_BOOK_SPECIALS);
    }

    private static void addPack(AddPackFindersEvent event, String name, ModConfigSpec.BooleanValue sw) {
        if (event.getPackType() != PackType.SERVER_DATA || !ParityConfig.on(sw)) {
            return;
        }
        event.addPackFinders(ResourceLocation.fromNamespaceAndPath("vbparity", "resourcepacks/" + name), PackType.SERVER_DATA,
            Component.literal("VanillaBackport Parity: " + name), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
