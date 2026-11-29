package com.coolfreeze23.vbparity.rng.mixin;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * p2-data residue: native registers the sulfur and cinnabar walls with Blocks.registerWall, i.e.
 * {@code ofLegacyCopy(base).forceSolidOn()}, like every stone wall. VB builds them from the plain shared block
 * properties, so their per-state legacy {@code solid} (and with it {@code blocksMotion}) came from the post-less
 * collision shapes. VB shares those properties with the full blocks, so the flag is applied per block here instead of
 * on the properties. The resin brick wall has no forceSolidOn natively either and is left alone.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class VbWallSolidMixin {
    @Unique
    private static final Set<ResourceLocation> VBP$FORCED_SOLID = Set.of(
        ResourceLocation.withDefaultNamespace("sulfur_wall"), ResourceLocation.withDefaultNamespace("polished_sulfur_wall"),
        ResourceLocation.withDefaultNamespace("sulfur_brick_wall"), ResourceLocation.withDefaultNamespace("cinnabar_wall"),
        ResourceLocation.withDefaultNamespace("polished_cinnabar_wall"), ResourceLocation.withDefaultNamespace("cinnabar_brick_wall"));

    @Inject(method = "calculateSolid", at = @At("HEAD"), cancellable = true)
    private void vbp$forceSolidWalls(CallbackInfoReturnable<Boolean> cir) {
        Block block = ((BlockBehaviour.BlockStateBase) (Object) this).getBlock();
        if (VBP$FORCED_SOLID.contains(BuiltInRegistries.BLOCK.getKey(block))) {
            cir.setReturnValue(true);
        }
    }
}
