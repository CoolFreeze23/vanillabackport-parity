package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-03: native {@code ItemInput.createItemStack}: the made stack is validated, {@code arguments.item.malformed} otherwise. */
@Mixin(ItemInput.class)
public abstract class ItemInputMixin {
    @Unique
    private static final DynamicCommandExceptionType VBP_MALFORMED_ITEM = new DynamicCommandExceptionType(
        error -> Component.translatableEscape("arguments.item.malformed", error));

    @Inject(method = "createItemStack", at = @At("RETURN"))
    private void vbp$validate(int count, boolean allowOversizedStacks, CallbackInfoReturnable<ItemStack> cir) throws CommandSyntaxException {
        if (ParityConfig.on(ParityConfig.NATIVE_ITEM_ARGUMENT_VALIDATION)) {
            ItemStack stack = cir.getReturnValue();
            String error = ItemStack.validateComponents(stack.getComponents()).error().map(e -> e.message()).orElse(null);
            if (error != null) {
                throw VBP_MALFORMED_ITEM.create(error);
            }
        }
    }
}
