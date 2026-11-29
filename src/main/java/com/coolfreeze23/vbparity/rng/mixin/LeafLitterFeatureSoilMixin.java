package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeSoilTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.blackgear.vanillabackport.common.level.worldgen.features.LeafLitterFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The #dirt split (see NativeSoilTags): VB's leaf litter tree-base check keeps the old meaning of #dirt (#substrate_overworld). */
@Mixin(value = LeafLitterFeature.class, remap = false)
public abstract class LeafLitterFeatureSoilMixin {
    @WrapOperation(method = "findTreeBase", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$nativeSoil(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        if (tag == BlockTags.DIRT && NativeSoilTags.on()) {
            return state.is(NativeSoilTags.SUBSTRATE_OVERWORLD);
        }
        return original.call(state, tag);
    }
}
