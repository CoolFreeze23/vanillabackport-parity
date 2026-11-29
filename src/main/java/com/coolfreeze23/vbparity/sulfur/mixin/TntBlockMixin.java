package com.coolfreeze23.vbparity.sulfur.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.sulfur.TntExplodes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SULFUR-15: native TntBlock with tnt_explodes off. prime() spawns nothing and returns false, so redstone, burning
 * projectiles and flint and steel leave the block in place; flint and steel / fire charges show "TNT explosions are
 * disabled" and pass; an exploded TNT block spawns no primed TNT (and draws no fuse random).
 */
@Mixin(TntBlock.class)
public abstract class TntBlockMixin {
    @Inject(method = "explode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"), cancellable = true)
    private static void vbp$noPrime(Level level, BlockPos pos, LivingEntity igniter, CallbackInfo ci) {
        if (TntExplodes.disabled(level)) {
            ci.cancel();
        }
    }

    @WrapOperation(
        method = {"onPlace", "neighborChanged", "onProjectileHit"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z")
    )
    private boolean vbp$keepUnprimed(Level level, BlockPos pos, boolean isMoving, Operation<Boolean> original) {
        return TntExplodes.disabled(level) ? false : original.call(level, pos, isMoving);
    }

    @Inject(method = "wasExploded", at = @At("HEAD"), cancellable = true)
    private void vbp$noChainReaction(Level level, BlockPos pos, Explosion explosion, CallbackInfo ci) {
        if (TntExplodes.disabled(level)) {
            ci.cancel();
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void vbp$disabledMessage(
        ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
        CallbackInfoReturnable<ItemInteractionResult> cir
    ) {
        if (!stack.is(Items.FLINT_AND_STEEL) && !stack.is(Items.FIRE_CHARGE) || !ParityConfig.NATIVE_GAMERULES.get()) {
            return;
        }
        if (level instanceof ServerLevel && TntExplodes.disabled(level)) {
            player.displayClientMessage(Component.translatable("block.minecraft.tnt.disabled"), true);
            // Native InteractionResult.PASS from useItemOn: no empty-hand use, the item's own useOn runs next.
            cir.setReturnValue(ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION);
        } else if (level.isClientSide()) {
            // Native prime() is false on the client (it cannot read the rule): no predicted removal, the server decides.
            cir.setReturnValue(ItemInteractionResult.sidedSuccess(true));
        }
    }
}
