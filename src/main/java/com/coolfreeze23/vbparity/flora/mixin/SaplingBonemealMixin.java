package com.coolfreeze23.vbparity.flora.mixin;

import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.wild.mixin.TrunkPlacerAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * TBLK-352 (vanilla half): native 26.2 SaplingBlock#isValidBonemealTarget. On the server, bone meal is only valid when
 * pos.above(base height of the grower's normal tree) is inside the build height (TreeGrower#getMinimumHeight; no tree:
 * 0); on the client it is false. 1.21.1 always returns true. The poplar sapling (26.3 content, which also rolls the
 * tree type first) keeps its own fix in the wild area.
 */
@Mixin(SaplingBlock.class)
public abstract class SaplingBonemealMixin {
    @Shadow
    @Final
    protected TreeGrower treeGrower;

    @Inject(method = "isValidBonemealTarget", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBonemealTarget(LevelReader level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_SAPLING_BONEMEAL.get() || state.is(ModBlocks.POPLAR_SAPLING.get())) {
            return;
        }
        if (!(level instanceof ServerLevel server)) {
            cir.setReturnValue(false);
            return;
        }
        int heightOffset = 0;
        ResourceKey<ConfiguredFeature<?, ?>> key = ((TreeGrowerAccessor) (Object) this.treeGrower).vbp$tree().orElse(null);
        if (key != null) {
            ConfiguredFeature<?, ?> feature = server.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(key);
            if (feature != null && feature.config() instanceof TreeConfiguration tree) {
                heightOffset = ((TrunkPlacerAccessor) tree.trunkPlacer).vbparity$baseHeight();
            }
        }
        cir.setReturnValue(!level.isOutsideBuildHeight(pos.above(heightOffset)));
    }
}
