package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VBLK-D01: native SweetBerryBushBlock.useWithoutItem drops harvest/sweet_berry_bush (two pools, two stacks, the
 * table's random sequence) instead of one stack from level.random; the client only reports success.
 */
@Mixin(SweetBerryBushBlock.class)
public abstract class BlockInteractLootMixins {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void vbp$harvestTable(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (!ParityConfig.NATIVE_BLOCK_INTERACT_LOOT.get() || state.getValue(SweetBerryBushBlock.AGE) <= 1) {
            return;
        }
        if (level instanceof ServerLevel server) {
            BlockInteractLoot.drop(server, BlockInteractLoot.HARVEST_SWEET_BERRY_BUSH, state, level.getBlockEntity(pos), null,
                (l, stack) -> Block.popResource(l, pos, stack));
            server.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + server.getRandom().nextFloat() * 0.4F);
            BlockState picked = state.setValue(SweetBerryBushBlock.AGE, 1);
            server.setBlock(pos, picked, 2);
            server.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        }
        cir.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
