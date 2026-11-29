package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VP-UI04: completing an end portal breaks (with drops) whatever is inside the 3x3 before the portal forms. */
@Mixin(EnderEyeItem.class)
public abstract class EnderEyeItemMixin {
    @WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z", ordinal = 1))
    private boolean vbp$destroyInterior(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        if (ParityConfig.NATIVE_END_PORTAL_INTERIOR.get()) {
            level.destroyBlock(pos, true, null);
        }
        return original.call(level, pos, state, flags);
    }
}
