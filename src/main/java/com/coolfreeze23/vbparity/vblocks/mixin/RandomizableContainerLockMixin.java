package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.ContainerLock;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Traces A-NEW-9 / E-NEW-8: native RandomizableContainerBlockEntity.createMenu (not for spectators) and
 * BeaconBlockEntity.createMenu send the locked notification at the container when they refuse.
 */
@Mixin({RandomizableContainerBlockEntity.class, BeaconBlockEntity.class})
public abstract class RandomizableContainerLockMixin {
    @Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
        at = @At("RETURN"))
    private void vbp$notify(int containerId, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (cir.getReturnValue() == null && ParityConfig.NATIVE_CONTAINER_LOCK.get()
            && ((Object) this instanceof BeaconBlockEntity || !player.isSpectator())) {
            BlockEntity self = (BlockEntity) (Object) this;
            ContainerLock.sendChestLockedNotifications(Vec3.atCenterOf(self.getBlockPos()), player,
                ((net.minecraft.world.MenuProvider) self).getDisplayName());
        }
    }
}
