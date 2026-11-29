package com.coolfreeze23.vbparity.rng.mixin;

import com.coolfreeze23.vbparity.rng.NativeSoilTags;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.SugarCaneBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The #dirt split (see NativeSoilTags): sugar cane stands on #supports_sugar_cane (it includes #sand, which 1.21.1 also checks). */
@Mixin(SugarCaneBlock.class)
public abstract class SugarCaneSoilMixin {
    @WrapOperation(method = "canSurvive", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$nativeSoil(BlockState state, TagKey<Block> tag, Operation<Boolean> original) {
        if (tag == BlockTags.DIRT && NativeSoilTags.on()) {
            return state.is(NativeSoilTags.SUPPORTS_SUGAR_CANE);
        }
        return original.call(state, tag);
    }
}
