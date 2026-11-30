package com.coolfreeze23.vbparity.vui.mixin.menu;

import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native SmithingMenu.slotsChanged: after the result is made, the server sets hasRecipeError (all three inputs, no
 * result) and syncs it; here it goes to clients with the channel in {@code vbparity:smithing_error} when it changes.
 * 1.21.1's SmithingMenu inherits slotsChanged, so the hook sits in ItemCombinerMenu.
 */
@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuSmithingErrorMixin extends AbstractContainerMenu {
    @Shadow
    @Final
    protected Player player;

    protected ItemCombinerMenuSmithingErrorMixin(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "slotsChanged", at = @At("TAIL"))
    private void vbp$recipeError(Container container, CallbackInfo ci) {
        if (!((Object) this instanceof SmithingMenu) || !(this.player instanceof ServerPlayer serverPlayer) || !NativeMenus.on()) {
            return;
        }
        SmithingErrorHolder holder = (SmithingErrorHolder) this;
        boolean error = NativeMenus.smithingError(this.getSlot(0).hasItem(), this.getSlot(1).hasItem(), this.getSlot(2).hasItem(),
            this.getSlot(3).hasItem());
        boolean changed = error != holder.vbp$hasRecipeError() || !holder.vbp$hasServerRecipeError();
        holder.vbp$setRecipeError(error);
        if (changed && serverPlayer.connection != null && serverPlayer.connection.hasChannel(NativeMenus.SmithingError.TYPE)) {
            PacketDistributor.sendToPlayer(serverPlayer, new NativeMenus.SmithingError(this.containerId, error));
        }
    }
}
