package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeSnbt;
import com.coolfreeze23.vbparity.systems.text.TextSwitches;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.arguments.StyleArgument;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIN-SERVER-05. Native {@code StyleArgument}: one SNBT value (which also covers JSON) decoded with the style codec; a
 * decoding error is {@code argument.style.invalid} at the start of the argument. Same switch as the component argument.
 */
@Mixin(StyleArgument.class)
public abstract class StyleArgumentMixin {
    @Unique
    private static final Collection<String> VBP_EXAMPLES = List.of("{bold: true}", "{color: 'red'}", "{}");

    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/network/chat/Style;", at = @At("HEAD"), cancellable = true)
    private void vbp$snbt(StringReader reader, CallbackInfoReturnable<Style> cir) throws CommandSyntaxException {
        if (!TextSwitches.text()) {
            return;
        }
        int cursor = reader.getCursor();
        Tag tag = NativeSnbt.parseAsArgument(reader);
        cir.setReturnValue(Style.Serializer.CODEC.parse(this.registries.createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow(message -> {
            reader.setCursor(cursor);
            return StyleArgument.ERROR_INVALID_JSON.createWithContext(reader, message);
        }));
    }

    @Inject(method = "getExamples", at = @At("HEAD"), cancellable = true)
    private void vbp$examples(CallbackInfoReturnable<Collection<String>> cir) {
        if (TextSwitches.text()) {
            cir.setReturnValue(VBP_EXAMPLES);
        }
    }
}
