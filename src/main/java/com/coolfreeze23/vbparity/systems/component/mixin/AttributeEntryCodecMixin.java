package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.AttributeDisplay;
import com.coolfreeze23.vbparity.systems.component.ComponentExtras;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The current game's {@code attribute_modifiers[].display} field (default/hidden/override) on the 1.21.1 entry codecs. */
@Mixin(ItemAttributeModifiers.Entry.class)
public abstract class AttributeEntryCodecMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<ItemAttributeModifiers.Entry> CODEC;

    @Shadow
    @Final
    @Mutable
    public static StreamCodec<RegistryFriendlyByteBuf, ItemAttributeModifiers.Entry> STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$nativeEntryCodec(CallbackInfo ci) {
        MapCodec<ItemAttributeModifiers.Entry> base = MapCodec.assumeMapUnsafe(CODEC);
        CODEC = RecordCodecBuilder.create(i -> i.group(
                base.forGetter(e -> e),
                AttributeDisplay.CODEC.optionalFieldOf("display", AttributeDisplay.DEFAULT).forGetter(e -> ComponentExtras.display(e.modifier())))
            .apply(i, (e, display) -> {
                ComponentExtras.withDisplay(e.modifier(), display);
                return e;
            }));
        StreamCodec<RegistryFriendlyByteBuf, ItemAttributeModifiers.Entry> baseStream = STREAM_CODEC;
        STREAM_CODEC = StreamCodec.of(
            (buf, e) -> {
                baseStream.encode(buf, e);
                AttributeDisplay.STREAM_CODEC.encode(buf, ComponentExtras.display(e.modifier()));
            },
            buf -> {
                ItemAttributeModifiers.Entry e = baseStream.decode(buf);
                ComponentExtras.withDisplay(e.modifier(), AttributeDisplay.STREAM_CODEC.decode(buf));
                return e;
            });
    }
}
