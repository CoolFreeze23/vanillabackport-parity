package com.coolfreeze23.vbparity.rdata.mixin;

import com.google.common.collect.BiMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** DATA-L01 (c): access to the parameter-set id map, filled with the native ids at common setup (NativeLootIds). */
@Mixin(LootContextParamSets.class)
public interface LootParamSetsNativeMixin {
    @Accessor("REGISTRY")
    static BiMap<ResourceLocation, LootContextParamSet> vbp$registry() {
        throw new AssertionError();
    }
}
