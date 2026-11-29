package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeSnbt;
import com.coolfreeze23.vbparity.systems.text.TextSwitches;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-29. Every 1.21.1 SNBT entry point goes through the current game's grammar: {@code readValue} is
 * {@code parseAsArgument}, {@code readStruct} is {@code parseCompoundAsArgument}, and {@code readSingleStruct} (used by
 * {@code parseTag} and the string codecs) is {@code parseCompoundFully}.
 */
@Mixin(TagParser.class)
public abstract class TagParserMixin {
    @Shadow
    @Final
    private StringReader reader;

    @Inject(method = "readValue", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeValue(CallbackInfoReturnable<Tag> cir) throws CommandSyntaxException {
        if (TextSwitches.snbt()) {
            cir.setReturnValue(NativeSnbt.parseAsArgument(this.reader));
        }
    }

    @Inject(method = "readStruct", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeStruct(CallbackInfoReturnable<CompoundTag> cir) throws CommandSyntaxException {
        if (TextSwitches.snbt()) {
            cir.setReturnValue(NativeSnbt.parseCompoundAsArgument(this.reader));
        }
    }

    @Inject(method = "readSingleStruct", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeSingleStruct(CallbackInfoReturnable<CompoundTag> cir) throws CommandSyntaxException {
        if (TextSwitches.snbt()) {
            cir.setReturnValue(NativeSnbt.parseCompoundFully(this.reader));
        }
    }
}
