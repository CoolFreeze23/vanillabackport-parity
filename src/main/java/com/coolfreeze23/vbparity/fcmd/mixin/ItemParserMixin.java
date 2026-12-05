package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.StringReader;
import net.minecraft.commands.arguments.item.ItemParser;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-03: the current game's item parser does not validate components; ItemInput does when the stack is made. */
@Mixin(ItemParser.class)
public abstract class ItemParserMixin {
    @WrapOperation(method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/commands/arguments/item/ItemParser$ItemResult;",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/commands/arguments/item/ItemParser;validateComponents(Lcom/mojang/brigadier/StringReader;Lnet/minecraft/core/Holder;Lnet/minecraft/core/component/DataComponentPatch;)V"))
    private static void vbp$noParseValidation(StringReader reader, Holder<Item> item, DataComponentPatch components, Operation<Void> original) {
        if (!ParityConfig.on(ParityConfig.NATIVE_ITEM_ARGUMENT_VALIDATION)) {
            original.call(reader, item, components);
        }
    }
}
