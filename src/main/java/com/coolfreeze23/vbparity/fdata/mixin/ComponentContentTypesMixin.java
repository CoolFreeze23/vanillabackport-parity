package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.fdata.text.NativeTextTypes;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.StringRepresentable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** FIN-SERVER-13/14/15. Text components read the native nbt and selector content codecs and the object type. */
@Mixin(ComponentSerialization.class)
public abstract class ComponentContentTypesMixin {
    @ModifyArg(method = "createCodec", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/chat/ComponentSerialization;createLegacyComponentMatcher([Lnet/minecraft/util/StringRepresentable;Ljava/util/function/Function;Ljava/util/function/Function;Ljava/lang/String;)Lcom/mojang/serialization/MapCodec;"),
        index = 0)
    private static StringRepresentable[] vbp$nativeContentTypes(StringRepresentable[] types) {
        return NativeTextTypes.withNativeTypes(types);
    }
}
