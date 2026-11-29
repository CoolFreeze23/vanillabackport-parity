package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VBLK-D01: native PumpkinBlock.useItemOn drops carve/pumpkin (4 seeds, its own random sequence) first, each stack as
 * a seed entity thrown out of the carved face, then plays the sound and turns the pumpkin into a carved pumpkin.
 */
@Mixin(PumpkinBlock.class)
public abstract class PumpkinCarveLootMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void vbp$carveTable(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
                                CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!ParityConfig.nativeCarveLoot() || !stack.canPerformAction(ItemAbilities.SHEARS_CARVE) || !(level instanceof ServerLevel server)) {
            return;
        }
        Direction clicked = hit.getDirection();
        Direction direction = clicked.getAxis() == Direction.Axis.Y ? player.getDirection().getOpposite() : clicked;
        BlockInteractLoot.drop(server, BlockInteractLoot.CARVE_PUMPKIN, state, level.getBlockEntity(pos), stack, (l, seeds) -> {
            ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5 + direction.getStepX() * 0.65, pos.getY() + 0.1,
                pos.getZ() + 0.5 + direction.getStepZ() * 0.65, seeds);
            RandomSource random = level.getRandom();
            entity.setDeltaMovement(0.05 * direction.getStepX() + random.nextDouble() * 0.02, 0.05, 0.05 * direction.getStepZ() + random.nextDouble() * 0.02);
            level.addFreshEntity(entity);
        });
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.setBlock(pos, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, direction), 11);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.gameEvent(player, GameEvent.SHEAR, pos);
        player.awardStat(Stats.ITEM_USED.get(Items.SHEARS));
        cir.setReturnValue(ItemInteractionResult.sidedSuccess(false));
    }
}
