package com.coolfreeze23.vbparity.rdata.mixin;

import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementTree;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerAdvancements.class)
public interface PlayerAdvancementsAccessor {
    @Accessor("tree")
    AdvancementTree vbp$tree();

    @Accessor("visible")
    Set<AdvancementHolder> vbp$visible();

    @Accessor("rootsToUpdate")
    Set<AdvancementNode> vbp$rootsToUpdate();

    @Accessor("isFirstPacket")
    void vbp$setFirstPacket(boolean value);
}
