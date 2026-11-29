package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeTextCodecs;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-28. JSON-string text codecs (item names, lore, book pages, sign lines, map banners) also read the current game's component form. */
@Mixin(ComponentSerialization.class)
public abstract class ComponentSerializationMixin {
    @ModifyReturnValue(method = "flatCodec", at = @At("RETURN"))
    private static Codec<Component> vbp$nativeFlat(Codec<Component> original, @Local(argsOnly = true) int maxSize) {
        return NativeTextCodecs.nativeFlat(original, maxSize);
    }
}
