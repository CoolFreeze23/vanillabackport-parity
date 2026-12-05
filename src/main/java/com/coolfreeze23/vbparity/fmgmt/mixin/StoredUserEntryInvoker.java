package com.coolfreeze23.vbparity.fmgmt.mixin;

import net.minecraft.server.players.StoredUserEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StoredUserEntry.class)
public interface StoredUserEntryInvoker {
    @Invoker("getUser")
    Object vbp$getUser();
}
