package com.coolfreeze23.vbparity.systems.component.mixin.client;

import com.coolfreeze23.vbparity.systems.component.type.CooldownGroups;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The item cooldown overlay of a stack with a native {@code cooldown_group} shows that group's cooldown. */
@Mixin(GuiGraphics.class)
public abstract class CooldownOverlayMixin {
    @WrapOperation(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemCooldowns;getCooldownPercent(Lnet/minecraft/world/item/Item;F)F"))
    private float vbp$groupPercent(ItemCooldowns cooldowns, Item item, float partial, Operation<Float> original,
                                   @Local(argsOnly = true) ItemStack stack) {
        var player = Minecraft.getInstance().player;
        if (player != null && CooldownGroups.group(stack) != null) {
            return CooldownGroups.percent(player, stack, partial);
        }
        return original.call(cooldowns, item, partial);
    }
}
