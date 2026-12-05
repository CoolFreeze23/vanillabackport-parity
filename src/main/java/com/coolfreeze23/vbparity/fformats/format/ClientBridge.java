package com.coolfreeze23.vbparity.fformats.format;

import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The few property checks that need client-only classes (the local player, key mappings, the camera). The client sets
 * {@link #INSTANCE} at startup; without a client (dedicated server, GameTests) these answer false, so the format classes
 * never load a client class.
 */
public interface ClientBridge {
    boolean shiftDown();

    boolean isCarried(ItemStack stack, @Nullable LivingEntity owner);

    boolean isSelected(ItemStack stack, @Nullable LivingEntity owner);

    boolean isViewEntity(@Nullable LivingEntity owner);

    boolean keybindExists(String name);

    boolean keybindDown(String name);

    boolean fishingRodCast(ItemStack stack, @Nullable LivingEntity owner);

    boolean isLocalPlayer(@Nullable LivingEntity owner);

    ClientBridge NONE = new ClientBridge() {
        @Override
        public boolean shiftDown() {
            return false;
        }

        @Override
        public boolean isCarried(ItemStack stack, @Nullable LivingEntity owner) {
            return false;
        }

        @Override
        public boolean isSelected(ItemStack stack, @Nullable LivingEntity owner) {
            return false;
        }

        @Override
        public boolean isViewEntity(@Nullable LivingEntity owner) {
            return false;
        }

        @Override
        public boolean keybindExists(String name) {
            return true;
        }

        @Override
        public boolean keybindDown(String name) {
            return false;
        }

        @Override
        public boolean fishingRodCast(ItemStack stack, @Nullable LivingEntity owner) {
            return false;
        }

        @Override
        public boolean isLocalPlayer(@Nullable LivingEntity owner) {
            return false;
        }
    };

    final class Holder {
        public static volatile ClientBridge INSTANCE = NONE;

        private Holder() {
        }
    }

    static ClientBridge get() {
        return Holder.INSTANCE;
    }
}
