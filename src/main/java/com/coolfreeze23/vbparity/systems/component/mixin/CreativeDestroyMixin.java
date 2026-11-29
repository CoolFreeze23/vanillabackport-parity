package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.ComponentExtras;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native {@code Item.canDestroyBlock}: a {@code tool} with {@code can_destroy_blocks_in_creative:false} stops creative breaking. */
@Mixin(CommonHooks.class)
public abstract class CreativeDestroyMixin {
    @WrapOperation(method = "fireBlockBreak",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/Item;canAttackBlock(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z"))
    private static boolean vbp$creativeDestroy(Item item, BlockState state, Level level, BlockPos pos, Player player, Operation<Boolean> original) {
        return original.call(item, state, level, pos, player) && ComponentExtras.toolAllowsDestroy(player.getMainHandItem(), player);
    }
}
