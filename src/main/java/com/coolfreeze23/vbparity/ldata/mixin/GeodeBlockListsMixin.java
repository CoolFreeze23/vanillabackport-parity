package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.coolfreeze23.vbparity.ldata.worldgen.WorldgenPredicates;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Predicate;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-F05: native geodes count invalid points with the configuration's {@code invalid_blocks} (1.21.1 hard-codes
 * {@code #geode_invalid_blocks} and ignores the field) and take {@code cannot_replace} as a holder set (inline lists).
 */
@Mixin(GeodeFeature.class)
public abstract class GeodeBlockListsMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vbp$invalidBlocks(BlockState state, TagKey<Block> tag, Operation<Boolean> original,
                                      @Local(argsOnly = true) FeaturePlaceContext<GeodeConfiguration> context) {
        if (tag == BlockTags.GEODE_INVALID_BLOCKS && NativeFeatureFields.enabled()) {
            return WorldgenPredicates.geodeInvalid(context.config().geodeBlockSettings, state);
        }
        return original.call(state, tag);
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/feature/GeodeFeature;isReplaceable(Lnet/minecraft/tags/TagKey;)Ljava/util/function/Predicate;"))
    private Predicate<BlockState> vbp$cannotReplace(TagKey<Block> tag, Operation<Predicate<BlockState>> original,
                                                    @Local(argsOnly = true) FeaturePlaceContext<GeodeConfiguration> context) {
        NativeFeatureFields.GeodeFields fields = NativeFeatureFields.of(context.config().geodeBlockSettings, NativeFeatureFields.GeodeFields.class);
        if (fields == null || fields.cannotReplace() == null) {
            return original.call(tag);
        }
        return WorldgenPredicates.notIn(fields.cannotReplace());
    }
}
