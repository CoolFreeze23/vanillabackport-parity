package com.coolfreeze23.vbparity.fmgmt.mixin;

import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerList.class)
public interface PlayerListMaxPlayersAccessor {
    @Mutable
    @Accessor("maxPlayers")
    void vbp$setMaxPlayers(int maxPlayers);
}
