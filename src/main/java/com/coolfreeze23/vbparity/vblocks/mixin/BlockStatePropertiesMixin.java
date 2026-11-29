package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.coolfreeze23.vbparity.vblocks.NativeBlockProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Blocks.java properties read at use time, so the switches work at runtime.
 * VBLK-P01/P02 requiresCorrectToolForDrops (NeoForge's harvest check and getDestroyProgress read it),
 * VBLK-P09 moving_piston isValidSpawn(Blocks::never), VBLK-P06/P07 map colours.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStatePropertiesMixin {
    @Shadow
    public abstract Block getBlock();

    @Shadow
    protected abstract BlockState asState();

    @Inject(method = "requiresCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void vbp$noTool(CallbackInfoReturnable<Boolean> cir) {
        if (VBlocks.on(ParityConfig.NATIVE_NO_TOOL_BLOCKS) && NativeBlockProperties.noToolNeeded(this.getBlock())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isValidSpawn", at = @At("HEAD"), cancellable = true)
    private void vbp$movingPistonNever(BlockGetter level, BlockPos pos, EntityType<?> entityType, CallbackInfoReturnable<Boolean> cir) {
        if (this.getBlock() == Blocks.MOVING_PISTON && VBlocks.on(ParityConfig.NATIVE_MOVING_PISTON_SPAWN)) {
            cir.setReturnValue(false);
        }
    }

    /** VBLK-P11: native SOUL_SAND has postProcess (Blocks::postProcessAbove), so generated soul sand is post-processed. */
    @Inject(method = "hasPostProcess", at = @At("HEAD"), cancellable = true)
    private void vbp$soulSandPostProcess(BlockGetter level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (this.getBlock() == Blocks.SOUL_SAND && VBlocks.on(ParityConfig.NATIVE_BUBBLE_COLUMN_POSTPROCESS)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getMapColor", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeMapColor(BlockGetter level, BlockPos pos, CallbackInfoReturnable<MapColor> cir) {
        if (VBlocks.on(ParityConfig.NATIVE_MAP_COLORS)) {
            MapColor color = NativeBlockProperties.mapColor(this.asState());
            if (color != null) {
                cir.setReturnValue(color);
            }
        }
    }
}
