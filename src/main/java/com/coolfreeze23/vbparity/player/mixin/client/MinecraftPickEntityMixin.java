package com.coolfreeze23.vbparity.player.mixin.client;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-IC04 (native_entity_pick): survival pick-block on an entity (boat, minecart, armor stand, item frame, painting,
 * leash knot, end crystal) selects the matching hotbar slot or swaps the item in from the main inventory, as the current
 * game's server-side handlePickItemFromEntity does for every game mode. 1.21.1 only picked entities in creative.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftPickEntityMixin {
    @Shadow
    @Nullable
    public HitResult hitResult;
    @Shadow
    @Nullable
    public LocalPlayer player;
    @Shadow
    @Nullable
    public MultiPlayerGameMode gameMode;

    @Inject(method = "pickBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAbilities()Lnet/minecraft/world/entity/player/Abilities;", ordinal = 0), cancellable = true)
    private void vbp$pickEntityInSurvival(CallbackInfo ci) {
        if (!ParityConfig.NATIVE_ENTITY_PICK.get() || this.player == null || this.gameMode == null
            || this.player.getAbilities().instabuild || !(this.hitResult instanceof EntityHitResult entityHit)) {
            return;
        }
        ci.cancel();
        ItemStack stack = entityHit.getEntity().getPickedResult(this.hitResult);
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Inventory inventory = this.player.getInventory();
        int slot = inventory.findSlotMatchingItem(stack);
        if (Inventory.isHotbarSlot(slot)) {
            inventory.selected = slot;
        } else if (slot != -1) {
            this.gameMode.handlePickItem(slot);
        }
    }
}
