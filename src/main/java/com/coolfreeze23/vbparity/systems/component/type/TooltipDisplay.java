package com.coolfreeze23.vbparity.systems.component.type;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Native 26.2 {@code minecraft:tooltip_display}. */
public record TooltipDisplay(boolean hideTooltip, java.util.Set<DataComponentType<?>> hiddenComponents) {
    private static final Codec<java.util.Set<DataComponentType<?>>> COMPONENT_SET_CODEC = DataComponentType.CODEC
        .listOf()
        .xmap(ReferenceLinkedOpenHashSet::new, List::copyOf);
    public static final Codec<TooltipDisplay> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("hide_tooltip", false).forGetter(TooltipDisplay::hideTooltip),
            COMPONENT_SET_CODEC.optionalFieldOf("hidden_components", java.util.Set.of()).forGetter(TooltipDisplay::hiddenComponents))
        .apply(i, TooltipDisplay::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TooltipDisplay> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, TooltipDisplay::hideTooltip,
        DataComponentType.STREAM_CODEC.apply(ByteBufCodecs.collection(ReferenceLinkedOpenHashSet::new)), TooltipDisplay::hiddenComponents,
        TooltipDisplay::new);
    public static final TooltipDisplay DEFAULT = new TooltipDisplay(false, java.util.Set.of());

    public boolean shows(DataComponentType<?> component) {
        return !this.hideTooltip && !this.hiddenComponents.contains(component);
    }
}
