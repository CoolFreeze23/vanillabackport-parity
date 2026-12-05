package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.ClientBridge;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;

/** The client-only property checks of the current game's item model properties. */
final class ClientBridgeImpl implements ClientBridge {
    @Override
    public boolean shiftDown() {
        return Screen.hasShiftDown();
    }

    @Override
    public boolean isCarried(ItemStack stack, @Nullable LivingEntity owner) {
        return owner instanceof LocalPlayer player && player.containerMenu.getCarried() == stack;
    }

    @Override
    public boolean isSelected(ItemStack stack, @Nullable LivingEntity owner) {
        return owner instanceof LocalPlayer player && player.getInventory().getSelected() == stack;
    }

    @Override
    public boolean isViewEntity(@Nullable LivingEntity owner) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity camera = minecraft.getCameraEntity();
        return camera != null ? owner == camera : owner == minecraft.player;
    }

    @Nullable
    private static KeyMapping key(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.options == null) {
            return null;
        }
        for (KeyMapping mapping : minecraft.options.keyMappings) {
            if (mapping.getName().equals(name)) {
                return mapping;
            }
        }
        return null;
    }

    @Override
    public boolean keybindExists(String name) {
        return key(name) != null;
    }

    @Override
    public boolean keybindDown(String name) {
        KeyMapping mapping = key(name);
        return mapping != null && mapping.isDown();
    }

    /** Native FishingRodCast: the player is fishing and this stack is in the arm FishingHookRenderer draws the line from. */
    @Override
    public boolean fishingRodCast(ItemStack stack, @Nullable LivingEntity owner) {
        if (owner instanceof Player player && player.fishing != null) {
            HumanoidArm arm = player.getMainHandItem().getItem() instanceof FishingRodItem ? player.getMainArm() : player.getMainArm().getOpposite();
            ItemStack held = arm == player.getMainArm() ? player.getMainHandItem() : player.getOffhandItem();
            return held == stack;
        }
        return false;
    }

    @Override
    public boolean isLocalPlayer(@Nullable LivingEntity owner) {
        return owner instanceof Player player && player.isLocalPlayer();
    }
}
