package com.coolfreeze23.vbparity.player.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The private impulse-context fields of Player (VP-MV07). */
@Mixin(Player.class)
public interface PlayerImpulseAccessor {
    @Accessor("currentImpulseContextResetGraceTime")
    int vbp$graceTime();

    @Accessor("currentImpulseContextResetGraceTime")
    void vbp$setGraceTime(int ticks);

    @Accessor("ignoreFallDamageFromCurrentImpulse")
    void vbp$setIgnoreFall(boolean ignore);
}
