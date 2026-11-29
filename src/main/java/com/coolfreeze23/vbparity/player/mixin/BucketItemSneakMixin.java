package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-UI02: the current game's BucketItem.emptyContents. A sneaking player who empties a bucket on a block that is not
 * air (a waterloggable block, grass, snow) places the fluid in the space next to the clicked face instead of
 * waterlogging or replacing the block. Dispensers (no player) are unchanged.
 */
@Mixin(BucketItem.class)
public abstract class BucketItemSneakMixin {
    @Shadow
    @Final
    public Fluid content;

    @Shadow
    public abstract boolean emptyContents(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult result, @Nullable ItemStack container);

    @Inject(method = "emptyContents(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/BlockHitResult;Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At("HEAD"), cancellable = true)
    private void vbp$sneakPlacesBeside(@Nullable Player player, Level level, BlockPos pos, @Nullable BlockHitResult result, @Nullable ItemStack container,
                                       CallbackInfoReturnable<Boolean> cir) {
        if (player != null && result != null && player.isShiftKeyDown() && this.content instanceof FlowingFluid
            && !level.getBlockState(pos).isAir() && ParityConfig.NATIVE_BUCKET_SNEAK.get()) {
            cir.setReturnValue(this.emptyContents(player, level, result.getBlockPos().relative(result.getDirection()), null, container));
        }
    }
}
