package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.ComponentExtras;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.component.Tool;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The current game's {@code tool.can_destroy_blocks_in_creative} field (default true) on the 1.21.1 tool codecs. */
@Mixin(Tool.class)
public abstract class ToolCodecMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<Tool> CODEC;

    @Shadow
    @Final
    @Mutable
    public static StreamCodec<RegistryFriendlyByteBuf, Tool> STREAM_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$nativeToolCodec(CallbackInfo ci) {
        MapCodec<Tool> base = MapCodec.assumeMapUnsafe(CODEC);
        CODEC = RecordCodecBuilder.create(i -> i.group(
                base.forGetter(t -> t),
                Codec.BOOL.optionalFieldOf("can_destroy_blocks_in_creative", true).forGetter(ComponentExtras::canDestroyBlocksInCreative))
            .apply(i, ComponentExtras::withCanDestroyInCreative));
        StreamCodec<RegistryFriendlyByteBuf, Tool> baseStream = STREAM_CODEC;
        STREAM_CODEC = StreamCodec.of(
            (buf, tool) -> {
                baseStream.encode(buf, tool);
                buf.writeBoolean(ComponentExtras.canDestroyBlocksInCreative(tool));
            },
            buf -> {
                Tool tool = baseStream.decode(buf);
                return ComponentExtras.withCanDestroyInCreative(tool, buf.readBoolean());
            });
    }
}
