package com.coolfreeze23.vbparity.vblocks;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Traces A-NEW-9 / E-NEW-8: native BaseContainerBlockEntity.sendChestLockedNotifications. */
public final class ContainerLock {
    private ContainerLock() {
    }

    public static void sendChestLockedNotifications(Vec3 pos, Player player, Component displayName) {
        Level level = player.level();
        player.displayClientMessage(Component.translatable("container.isLocked", displayName), true);
        if (!level.isClientSide) {
            level.playSound(null, pos.x(), pos.y(), pos.z(), SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }
}
