package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vblocks.ContainerLock;
import net.minecraft.network.chat.Component;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Traces A-NEW-9 / E-NEW-8: native lock checks are silent (LockCode.canUnlock); the menu opener sends the
 * notification: "container.isLocked" to the player and CHEST_LOCKED played at the container for everyone nearby
 * (1.21.1: a notify sound for the player only, at the player).
 */
@Mixin(BaseContainerBlockEntity.class)
public abstract class ContainerLockMixins {
    @Inject(method = "canUnlock", at = @At("HEAD"), cancellable = true)
    private static void vbp$silent(Player player, LockCode code, Component displayName, CallbackInfoReturnable<Boolean> cir) {
        if (ParityConfig.NATIVE_CONTAINER_LOCK.get()) {
            cir.setReturnValue(player.isSpectator() || code.unlocksWith(player.getMainHandItem()));
        }
    }

    @Inject(method = "createMenu(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/inventory/AbstractContainerMenu;",
        at = @At("RETURN"))
    private void vbp$notify(int containerId, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (cir.getReturnValue() == null && ParityConfig.NATIVE_CONTAINER_LOCK.get()) {
            BaseContainerBlockEntity self = (BaseContainerBlockEntity) (Object) this;
            ContainerLock.sendChestLockedNotifications(Vec3.atCenterOf(self.getBlockPos()), player, self.getDisplayName());
        }
    }
}
