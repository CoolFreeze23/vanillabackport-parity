package com.coolfreeze23.vbparity.fmgmt.mixin;

import java.util.Map;
import net.minecraft.server.players.StoredUserList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(StoredUserList.class)
public interface StoredUserListAccessor<K> {
    @Accessor("map")
    Map<String, ?> vbp$map();

    @Invoker("contains")
    boolean vbp$contains(K user);

    @Invoker("getKeyForUser")
    String vbp$getKeyForUser(K user);
}
