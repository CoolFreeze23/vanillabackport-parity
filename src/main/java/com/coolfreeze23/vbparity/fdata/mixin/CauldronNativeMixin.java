package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.behavior.NativeCauldrons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-10. Native cauldron interactions (see NativeCauldrons). */
@Mixin(AbstractCauldronBlock.class)
public abstract class CauldronNativeMixin {
    @Shadow
    @Final
    protected CauldronInteraction.InteractionMap interactions;

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCauldron(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                    BlockHitResult hit, CallbackInfoReturnable<ItemInteractionResult> cir) {
        ItemInteractionResult result = NativeCauldrons.use(this.interactions, stack, state, level, pos, player);
        if (result != null) {
            cir.setReturnValue(result);
        }
    }
}
