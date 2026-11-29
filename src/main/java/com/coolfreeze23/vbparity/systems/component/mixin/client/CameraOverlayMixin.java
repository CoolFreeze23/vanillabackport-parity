package com.coolfreeze23.vbparity.systems.component.mixin.client;

import com.coolfreeze23.vbparity.systems.component.NativeEquip;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native {@code equippable.camera_overlay}: worn items in their slot draw that texture over the first-person view. */
@Mixin(Gui.class)
public abstract class CameraOverlayMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "renderCameraOverlays", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getTicksFrozen()I", ordinal = 0))
    private void vbp$cameraOverlays(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (this.minecraft.player == null || !this.minecraft.options.getCameraType().isFirstPerson() || this.minecraft.player.isScoping()) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack item = this.minecraft.player.getItemBySlot(slot);
            Equippable equippable = NativeEquip.equippable(item);
            if (equippable != null && equippable.equipmentSlot() == slot && equippable.cameraOverlay().isPresent()) {
                ((GuiInvoker) (Object) this).vbp$renderTextureOverlay(graphics, equippable.cameraOverlay().get().withPath(p -> "textures/" + p + ".png"), 1.0F);
            }
        }
    }

    /** The carved pumpkin's blur now comes from its default {@code camera_overlay}; the 1.21.1 hardcoded draw stands aside. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "renderCameraOverlays",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$pumpkinFromComponent(ItemStack stack, net.minecraft.world.item.Item item,
                                             com.llamalad7.mixinextras.injector.wrapoperation.Operation<Boolean> original) {
        Equippable equippable = NativeEquip.equippable(stack);
        if (equippable != null && equippable.cameraOverlay().isPresent()) {
            return false;
        }
        return original.call(stack, item);
    }
}
