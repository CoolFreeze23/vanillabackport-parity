package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.sweep.mobs.NativeShearing;
import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The shears dispenser as native {@code ShearsDispenseItemBehavior}:
 * <ul>
 *   <li>the four vanilla shearable mobs are sheared once (see {@link NativeShearing});</li>
 *   <li>VP-TW17: a full hive drops harvest/beehive with the dispensed shears as the tool, as native
 *   {@code BeehiveBlock.dropHoneycomb(level, tool, ...)} does (vblocks' hook rolls the table).</li>
 * </ul>
 */
@Mixin(ShearsDispenseItemBehavior.class)
public abstract class ShearsDispenseNativeMixin {
    @WrapOperation(method = "tryShearLivingEntity", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/common/IShearable;onSheared(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"))
    private static List<ItemStack> vbp$nativeShear(IShearable target, Player player, ItemStack tool, Level level, BlockPos pos, Operation<List<ItemStack>> original) {
        return NativeShearing.onSheared(target, player, tool, level, pos, () -> original.call(target, player, tool, level, pos));
    }

    @WrapOperation(method = "execute", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/core/dispenser/ShearsDispenseItemBehavior;tryShearBeehive(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;)Z"))
    private boolean vbp$hiveTool(ServerLevel level, BlockPos pos, Operation<Boolean> original,
                                 @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ItemStack tool) {
        ItemStack previous = BlockInteractLoot.HIVE_TOOL.get();
        BlockInteractLoot.HIVE_TOOL.set(tool);
        try {
            return original.call(level, pos);
        } finally {
            BlockInteractLoot.HIVE_TOOL.set(previous);
        }
    }
}
