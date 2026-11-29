package com.coolfreeze23.vbparity.village.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.ai.gossip.GossipContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** PAS-VB-11: native {@code GossipContainer.clear()}. */
@Mixin(GossipContainer.class)
public interface GossipContainerAccessor {
    @Accessor("gossips")
    Map<UUID, ?> vbp$gossips();
}
