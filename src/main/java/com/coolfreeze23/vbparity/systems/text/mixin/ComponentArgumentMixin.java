package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeSnbt;
import com.coolfreeze23.vbparity.systems.text.TextSwitches;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-28. Native {@code ComponentArgument}: the argument is one SNBT value (which also covers JSON), decoded with the
 * component codec; a decoding error is {@code argument.component.invalid} at the start of the argument.
 */
@Mixin(ComponentArgument.class)
public abstract class ComponentArgumentMixin {
    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/network/chat/Component;", at = @At("HEAD"), cancellable = true)
    private void vbp$snbt(StringReader reader, CallbackInfoReturnable<Component> cir) throws CommandSyntaxException {
        if (!TextSwitches.text()) {
            return;
        }
        int cursor = reader.getCursor();
        Tag tag = NativeSnbt.parseAsArgument(reader);
        cir.setReturnValue(ComponentSerialization.CODEC.parse(this.registries.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow(message -> {
            reader.setCursor(cursor);
            return ComponentArgument.ERROR_INVALID_JSON.createWithContext(reader, message);
        }));
    }
}
