package com.coolfreeze23.vbparity.systems.component;

import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ItemSubPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;

/** Native 26.2 {@code minecraft:villager/variant} component predicate (VillagerTypePredicate), for items and entities. */
public record VillagerVariantPredicate(HolderSet<VillagerType> villagerTypes) implements ItemSubPredicate {
    public static final Codec<VillagerVariantPredicate> CODEC = RegistryCodecs.homogeneousList(Registries.VILLAGER_TYPE)
        .xmap(VillagerVariantPredicate::new, VillagerVariantPredicate::villagerTypes);
    public static final ItemSubPredicate.Type<VillagerVariantPredicate> TYPE = new ItemSubPredicate.Type<>(CODEC);

    @Override
    public boolean matches(ItemStack stack) {
        VillagerType type = com.coolfreeze23.vbparity.village.VillageData.villagerVariant(stack);
        return type != null && this.villagerTypes.contains(BuiltInRegistries.VILLAGER_TYPE.wrapAsHolder(type));
    }

    public boolean matches(Entity entity) {
        return entity instanceof VillagerDataHolder holder
            && this.villagerTypes.contains(BuiltInRegistries.VILLAGER_TYPE.wrapAsHolder(holder.getVariant()));
    }
}
