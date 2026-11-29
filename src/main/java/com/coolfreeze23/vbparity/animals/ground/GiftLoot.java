package com.coolfreeze23.vbparity.animals.ground;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Native {@code LivingEntity.dropFromGiftLootTable}: ORIGIN + THIS_ENTITY, GIFT set; true when something dropped. */
public final class GiftLoot {
    public static final ResourceKey<LootTable> ARMADILLO_SHED = key("gameplay/armadillo_shed");
    public static final ResourceKey<LootTable> TURTLE_GROW = key("gameplay/turtle_grow");
    /** Native type is entity_interact, which 1.21.1 lacks; the table ships as gift (the same parameters it reads). */
    public static final ResourceKey<LootTable> ARMADILLO_BRUSH = key("brush/armadillo");

    private GiftLoot() {
    }

    private static ResourceKey<LootTable> key(String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace(path));
    }

    public static boolean drop(ServerLevel level, Entity entity, ResourceKey<LootTable> key, Consumer<ItemStack> consumer) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, entity.position())
            .withParameter(LootContextParams.THIS_ENTITY, entity)
            .create(LootContextParamSets.GIFT);
        List<ItemStack> drops = table.getRandomItems(params);
        if (drops.isEmpty()) {
            return false;
        }
        drops.forEach(consumer);
        return true;
    }
}
