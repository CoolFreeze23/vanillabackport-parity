package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Trace S-NEW-3 (native_place_order): the NeoForge replay after useOn is skipped; onPlace and the updates already ran. */
@Mixin(CommonHooks.class)
public abstract class PlaceOrderHooksMixin {
    @WrapWithCondition(method = "onPlaceItemIntoWorld", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;onPlace(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)V"))
    private static boolean vbp$noLateOnPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        return !ParityConfig.NATIVE_PLACE_ORDER.get();
    }

    @WrapWithCondition(method = "onPlaceItemIntoWorld", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;markAndNotifyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;II)V"))
    private static boolean vbp$noLateNotify(Level level, BlockPos pos, LevelChunk chunk, BlockState old, BlockState state, int flags, int recursion) {
        return !ParityConfig.NATIVE_PLACE_ORDER.get();
    }
}
