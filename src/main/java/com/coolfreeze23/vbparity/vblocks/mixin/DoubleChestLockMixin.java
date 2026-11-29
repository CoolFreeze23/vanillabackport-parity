package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.ContainerLock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Trace A-NEW-9: native double-chest menu refuses with sendChestLockedNotifications at the point between the two
 * halves, naming the large chest ("Large Chest" or its custom name). The two halves' lock checks are silent.
 */
@Mixin(ChestBlock.class)
public abstract class DoubleChestLockMixin {
    @WrapOperation(method = "useWithoutItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;openMenu(Lnet/minecraft/world/MenuProvider;)Ljava/util/OptionalInt;"))
    private OptionalInt vbp$doubleChestLocked(Player player, MenuProvider provider, Operation<OptionalInt> original,
                                             @Local(argsOnly = true) BlockState state, @Local(argsOnly = true) BlockPos pos) {
        OptionalInt result = original.call(player, provider);
        if (result.isEmpty() && provider != null && !(provider instanceof BlockEntity) && !player.isSpectator()
            && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE && ParityConfig.NATIVE_CONTAINER_LOCK.get()) {
            // native: first = the half the combiner treats as first; the centre between both halves is the same either way
            Direction connected = ChestBlock.getConnectedDirection(state);
            Vec3 center = Vec3.atCenterOf(pos).add(connected.getStepX() / 2.0, 0.0, connected.getStepZ() / 2.0);
            ContainerLock.sendChestLockedNotifications(center, player, provider.getDisplayName());
        }
        return result;
    }
}
