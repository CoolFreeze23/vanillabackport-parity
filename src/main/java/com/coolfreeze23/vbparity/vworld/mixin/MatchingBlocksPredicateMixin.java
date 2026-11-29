package com.coolfreeze23.vbparity.vworld.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vworld.WorldSwitches;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.StateTestingPredicate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * WORLD-24: 26.2 rewrote every worldgen "is this air" check (all the patch, flower and mushroom features, cave vines,
 * lush cave vegetation, spore blossoms, rooted azaleas, underground lava lakes, grass bone meal) from
 * matching_blocks minecraft:air to matching_block_tag #minecraft:air, so cave air and void air pass too. The only one
 * left on plain air is disk_sand's below-check, which has an offset. So a matching_blocks predicate on exactly
 * minecraft:air with no offset tests #air. The random draws of the patch features are the same in both versions (the
 * symmetric trapezoid offset is nextInt(n+1) - nextInt(n+1) per axis, like RandomPatchFeature).
 */
@Mixin(targets = "net.minecraft.world.level.levelgen.blockpredicates.MatchingBlocksPredicate")
public abstract class MatchingBlocksPredicateMixin extends StateTestingPredicate {
    @Shadow
    @Final
    private HolderSet<Block> blocks;

    @Unique
    private Boolean vbp$plainAir;

    protected MatchingBlocksPredicateMixin(Vec3i offset) {
        super(offset);
    }

    @ModifyReturnValue(method = "test(Lnet/minecraft/world/level/block/state/BlockState;)Z", at = @At("RETURN"))
    private boolean vbp$airTag(boolean matches, BlockState state) {
        if (matches || !this.vbp$isPlainAir() || !WorldSwitches.on(ParityConfig.NATIVE_AIR_PREDICATES)) {
            return matches;
        }
        return state.is(BlockTags.AIR);
    }

    @Unique
    private boolean vbp$isPlainAir() {
        Boolean plain = this.vbp$plainAir;
        if (plain == null) {
            plain = Vec3i.ZERO.equals(this.offset) && this.blocks.size() == 1 && this.blocks.get(0).value() == Blocks.AIR;
            this.vbp$plainAir = plain;
        }
        return plain;
    }
}
