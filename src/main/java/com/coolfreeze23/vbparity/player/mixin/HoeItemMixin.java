package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-TW04: the current game's HoeItem.onlyIfAirAbove refuses the bottom face for grass, dirt paths, dirt and coarse dirt
 * (NeoForge's HOE_TILL path only checks for air above). Rooted dirt still tills from any face.
 */
@Mixin(HoeItem.class)
public abstract class HoeItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void vbp$noBottomFace(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getClickedFace() != Direction.DOWN || !ParityConfig.NATIVE_HOE_FACE.get()) {
            return;
        }
        Block block = context.getLevel().getBlockState(context.getClickedPos()).getBlock();
        if (block == Blocks.GRASS_BLOCK || block == Blocks.DIRT_PATH || block == Blocks.DIRT || block == Blocks.COARSE_DIRT) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
}
