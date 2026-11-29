package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PotionNames;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-ME07: the current game's {@code potion_contents.custom_name}. 1.21.1's record has no such component, so the name
 * rides beside the record ({@link PotionNames}): the full codec and the network codec read and write it, and potion
 * and tipped-arrow names use it ({@code item.minecraft.potion.effect.<custom_name>}).
 */
@Mixin(PotionContents.class)
public abstract class PotionContentsNameMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;create(Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;", ordinal = 0))
    private static Codec<PotionContents> vbp$namedCodec(Codec<PotionContents> full) {
        return PotionNames.withName(full);
    }

    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/codec/StreamCodec;composite(Lnet/minecraft/network/codec/StreamCodec;Ljava/util/function/Function;Lnet/minecraft/network/codec/StreamCodec;Ljava/util/function/Function;Lnet/minecraft/network/codec/StreamCodec;Ljava/util/function/Function;Lcom/mojang/datafixers/util/Function3;)Lnet/minecraft/network/codec/StreamCodec;", ordinal = 0))
    private static StreamCodec<RegistryFriendlyByteBuf, PotionContents> vbp$namedStream(StreamCodec<RegistryFriendlyByteBuf, PotionContents> stream) {
        return PotionNames.withName(stream);
    }
}
