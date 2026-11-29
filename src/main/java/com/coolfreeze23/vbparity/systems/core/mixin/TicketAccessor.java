package com.coolfreeze23.vbparity.systems.core.mixin;

import net.minecraft.server.level.Ticket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Ticket.class)
public interface TicketAccessor {
    @Accessor("createdTick")
    long vbp$createdTick();

    @Accessor("createdTick")
    void vbp$setCreatedTick(long tick);

    @Accessor("key")
    Object vbp$key();
}
