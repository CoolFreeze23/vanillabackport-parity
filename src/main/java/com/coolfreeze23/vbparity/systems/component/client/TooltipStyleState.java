package com.coolfreeze23.vbparity.systems.component.client;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** The tooltip_style of the stack whose tooltip is being drawn (render thread only). */
public final class TooltipStyleState {
    @Nullable
    public static ResourceLocation style;

    private TooltipStyleState() {
    }
}
