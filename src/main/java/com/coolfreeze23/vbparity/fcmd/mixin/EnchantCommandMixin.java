package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.EnchantCommand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-09 (4): the "incompatible enchantment" error names the item's hover name (its custom name when it has one). */
@Mixin(EnchantCommand.class)
public abstract class EnchantCommandMixin {
    @WrapOperation(method = "enchant", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/Item;getName(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/network/chat/Component;"))
    private static Component vbp$hoverName(Item item, ItemStack stack, Operation<Component> original) {
        return ParityConfig.on(ParityConfig.NATIVE_COMMAND_MESSAGES) ? stack.getHoverName() : original.call(item, stack);
    }
}
