package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * PAS-VB-09, PAS-VB-10, PAS-VB-12: the native villager data hooks. The {@code villager_picks_up} item tag, the
 * {@code baby_gift} / {@code unemployed_gift} hero gift tables, and the {@code minecraft:villager/variant} data
 * component (registered only when no other mod registered that id; the code works with whichever one holds it).
 */
public final class VillageData {
    public static final TagKey<Item> VILLAGER_PICKS_UP = TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("villager_picks_up"));
    public static final ResourceKey<LootTable> BABY_VILLAGER_GIFT = ResourceKey.create(Registries.LOOT_TABLE,
        ResourceLocation.withDefaultNamespace("gameplay/hero_of_the_village/baby_gift"));
    public static final ResourceKey<LootTable> UNEMPLOYED_GIFT = ResourceKey.create(Registries.LOOT_TABLE,
        ResourceLocation.withDefaultNamespace("gameplay/hero_of_the_village/unemployed_gift"));
    public static final ResourceLocation VILLAGER_VARIANT_ID = ResourceLocation.withDefaultNamespace("villager/variant");

    private VillageData() {
    }

    /** Native {@code DataComponents.VILLAGER_VARIANT}: a villager type holder, persistent and synced. */
    static void registerComponent(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> {
            if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(VILLAGER_VARIANT_ID)) {
                helper.register(VILLAGER_VARIANT_ID, DataComponentType.<Holder<VillagerType>>builder()
                    .persistent(BuiltInRegistries.VILLAGER_TYPE.holderByNameCodec())
                    .networkSynchronized(ByteBufCodecs.holderRegistry(Registries.VILLAGER_TYPE))
                    .build());
            }
        });
    }

    /** The villager type a stack's {@code villager/variant} component names, whichever mod registered the type. */
    @Nullable
    public static VillagerType villagerVariant(ItemStack stack) {
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(VILLAGER_VARIANT_ID);
        if (type == null) {
            return null;
        }
        Object value = stack.get(type);
        if (value instanceof Holder<?> holder && holder.value() instanceof VillagerType t) {
            return t;
        }
        if (value instanceof VillagerType t) {
            return t;
        }
        if (value instanceof ResourceKey<?> key) {
            return BuiltInRegistries.VILLAGER_TYPE.get(key.location());
        }
        return null;
    }

    /** Native {@code Villager/ZombieVillager.applyImplicitComponent(VILLAGER_VARIANT)}: sets the type from the stack. */
    public static <T extends Entity> Consumer<T> appendVariantConfig(Consumer<T> consumer, ItemStack stack) {
        if (!ParityConfig.NATIVE_VILLAGER_DATA.get()) {
            return consumer;
        }
        VillagerType variant = villagerVariant(stack);
        if (variant == null) {
            return consumer;
        }
        return consumer.andThen(entity -> {
            if (entity instanceof VillagerDataHolder holder) {
                holder.setVillagerData(holder.getVillagerData().setType(variant));
            }
        });
    }
}
