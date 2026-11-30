package com.coolfreeze23.vbparity.ai.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native Entity.getOnPos(float): walls and fence gates remain the supporting block for any yOffset > 1e-5F (including
 * 0.500001F in getBlockPosBelowThatAffectsMyMovement). NeoForge's collisionExtendsVertically check is gated by
 * yOffset <= 0.5, so standing on a wall or fence gate reads the block below it instead.
 */
@Mixin(Entity.class)
public abstract class EntityWallGateSupportMixin {
    @Shadow
    public Optional<BlockPos> mainSupportingBlockPos;

    @Shadow
    public abstract Level level();

    @Inject(method = "getOnPos(F)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private void vbp$wallAndGateSupport(float yOffset, CallbackInfoReturnable<BlockPos> cir) {
        if (yOffset > 0.5F && this.mainSupportingBlockPos.isPresent()
                && ParityConfig.NATIVE_WALL_GATE_SUPPORT.get()) {
            BlockPos pos = this.mainSupportingBlockPos.get();
            BlockState state = this.level().getBlockState(pos);
            if (state.is(BlockTags.WALLS) || state.getBlock() instanceof FenceGateBlock) {
                cir.setReturnValue(pos);
            }
        }
    }
}
