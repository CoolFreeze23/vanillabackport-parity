package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeTextCodecs;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-28. {@code Style.Serializer.MAP_CODEC} (and so CODEC, the component codec and its network form) reads the current game's keys. */
@Mixin(Style.Serializer.class)
public abstract class StyleSerializerMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<Style> vbp$nativeKeys(MapCodec<Style> original) {
        return NativeTextCodecs.nativeStyle(original);
    }
}
