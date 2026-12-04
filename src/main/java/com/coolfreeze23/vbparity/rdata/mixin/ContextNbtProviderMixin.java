package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.ContextNbtTargetsCodec;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-L01: the native {@code minecraft:context} nbt provider also names {@code target_entity} and
 * {@code interacting_entity}. Those decode to getters reading the native parameters (absent from every 1.21.1 context,
 * so the provider gives no tag, as natively when the parameter is missing). Other names decode as before.
 */
@Mixin(ContextNbtProvider.class)
public abstract class ContextNbtProviderMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/PrimitiveCodec;xmap(Ljava/util/function/Function;Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
    private static Codec<Object> vbp$nativeTargets(Codec<Object> inner) {
        return new ContextNbtTargetsCodec(inner);
    }

}
