package com.coolfreeze23.vbparity.animals.ground;

import java.util.List;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.Vec3;

/**
 * PAS-DS-09 / PAS-DS-10: the native shearing, harvest and sheep death tables, in 1.21.1 syntax (sheep colour and
 * sheared state as an NBT predicate, the mooshroom by its type_specific variant, the beehive as a block table).
 */
public final class ShearingLoot {
    public static final ResourceKey<LootTable> SHEAR_SHEEP = key("minecraft", "shearing/sheep");
    public static final ResourceKey<LootTable> SHEAR_MOOSHROOM = key("minecraft", "shearing/mooshroom");

    private ShearingLoot() {
    }

    public static ResourceKey<LootTable> key(String namespace, String path) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    /** The 1.21.1 colour table (wool plus the 1.21.1 mutton table), kept for the switch-off case. */
    public static ResourceKey<LootTable> legacySheep(String colour) {
        return key("vbparity", "entities/sheep_legacy/" + colour);
    }

    public static List<ItemStack> shearing(ServerLevel level, Entity entity, ResourceKey<LootTable> key) {
        LootParams params = new LootParams.Builder(level)
            .withParameter(LootContextParams.ORIGIN, entity.position())
            .withParameter(LootContextParams.THIS_ENTITY, entity)
            .create(LootContextParamSets.SHEARING);
        return level.getServer().reloadableRegistries().getLootTable(key).getRandomItems(params);
    }
}
