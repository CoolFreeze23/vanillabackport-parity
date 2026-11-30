package com.coolfreeze23.vbparity.sweep.env;

import net.minecraft.resources.ResourceLocation;

/** Native {@code ClockManager} as the timeline samplers see it: the total ticks of a world clock, by clock id. */
@FunctionalInterface
public interface EnvClocks {
    long getTotalTicks(ResourceLocation clock);
}
