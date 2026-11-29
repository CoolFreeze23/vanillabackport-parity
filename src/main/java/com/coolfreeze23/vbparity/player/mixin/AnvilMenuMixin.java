package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The current game's AnvilMenu (native_anvil).
 * <ul>
 *   <li>VP-IP01: when the only charge is the rename ({@code onlyRenaming}), taking the result leaves the second item in
 *   its slot.</li>
 *   <li>VP-IP07: when nothing would change (price 0) the cost is 0, so no "Too Expensive!" for an untouched item.</li>
 * </ul>
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    @Unique
    private boolean vbp$onlyRenaming;

    @Inject(method = "createResult", at = @At("HEAD"))
    private void vbp$resetRenaming(CallbackInfo ci) {
        this.vbp$onlyRenaming = false;
    }

    @ModifyArg(method = "createResult", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/DataSlot;set(I)V", ordinal = 0),
        slice = @Slice(from = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(JJJ)J")))
    private int vbp$finalPrice(int cost, @Local(ordinal = 0) int price, @Local(ordinal = 1) int namingCost) {
        this.vbp$onlyRenaming = namingCost == price && namingCost > 0;
        return price <= 0 && ParityConfig.NATIVE_ANVIL.get() ? 0 : cost;
    }

    /** 1.21.1 clears slot 0 (which re-runs createResult) before slot 1, so the flag is read when the take starts. */
    @Unique
    private boolean vbp$takeOnlyRenaming;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void vbp$rememberRenaming(Player player, ItemStack stack, CallbackInfo ci) {
        this.vbp$takeOnlyRenaming = this.vbp$onlyRenaming;
    }

    @WrapWithCondition(method = "onTake", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/Container;setItem(ILnet/minecraft/world/item/ItemStack;)V", ordinal = 3))
    private boolean vbp$keepSacrifice(Container container, int slot, ItemStack stack) {
        return !(this.vbp$takeOnlyRenaming && ParityConfig.NATIVE_ANVIL.get());
    }
}
