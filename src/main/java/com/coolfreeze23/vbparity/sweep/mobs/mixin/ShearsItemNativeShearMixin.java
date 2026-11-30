package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.sweep.mobs.NativeShearing;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native player shearing of sheep, mooshrooms, snow golems and bogged (see {@link NativeShearing}). */
@Mixin(ShearsItem.class)
public abstract class ShearsItemNativeShearMixin {
    @WrapOperation(method = "interactLivingEntity", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/common/IShearable;onSheared(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"))
    private List<ItemStack> vbp$nativeShear(IShearable target, Player player, ItemStack tool, Level level, BlockPos pos, Operation<List<ItemStack>> original) {
        return NativeShearing.onSheared(target, player, tool, level, pos, () -> original.call(target, player, tool, level, pos));
    }
}
