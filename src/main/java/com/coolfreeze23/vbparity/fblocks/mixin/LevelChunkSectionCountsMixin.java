package com.coolfreeze23.vbparity.fblocks.mixin;

import com.coolfreeze23.vbparity.fblocks.FBlocks;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * FIN-BLOCKS-05: native sections change tickingFluidCount only for random-ticking fluids (as the 1.21.1 load-time
 * recount already does), so placed water no longer pulls a section into the random-tick pass and water removals no
 * longer cancel lava in the count; and the load-time recount adds each block once to nonEmptyBlockCount (1.21.1 adds
 * fluids a second time). NeoForge's isEmpty test (MC-232360) is kept.
 */
@Mixin(LevelChunkSection.class)
public abstract class LevelChunkSectionCountsMixin {
    @Shadow
    private short nonEmptyBlockCount;

    @Shadow
    @Final
    private PalettedContainer<BlockState> states;

    @WrapOperation(method = "setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/FluidState;isEmpty()Z"))
    private boolean vbp$onlyTickingFluids(FluidState fluid, Operation<Boolean> original) {
        return original.call(fluid) || (!fluid.isRandomlyTicking() && FBlocks.on(ParityConfig.NATIVE_SECTION_FLUID_COUNTS));
    }

    @Inject(method = "recalcBlockCounts", at = @At("TAIL"))
    private void vbp$nativeNonEmptyCount(CallbackInfo ci) {
        if (FBlocks.on(ParityConfig.NATIVE_SECTION_FLUID_COUNTS)) {
            this.nonEmptyBlockCount = (short) FBlocks.countNonEmptyBlocks(this.states);
        }
    }
}
