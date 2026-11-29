package com.coolfreeze23.vbparity.sulfur;

import com.blackgear.vanillabackport.common.api.modules.leash_behavior.LeashPhysics;
import com.coolfreeze23.vbparity.misc.MiscContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * AI-SLF-D1: native Entity#shearOffAllLeashConnections(null) for a shears dispenser. VB already backports it for players
 * (LeashInteraction, on every entity); this is the dispenser half, with VB's own LeashPhysics#dropAllLeashConnections and
 * native's item.shears.snip sound at the entity's block position in the entity's sound source.
 */
public final class SulfurLeash {
    private SulfurLeash() {
    }

    public static boolean shearOffAllLeashConnections(Entity entity) {
        boolean dropped = LeashPhysics.dropAllLeashConnections(entity, null);
        if (dropped && entity.level() instanceof ServerLevel level) {
            level.playSound(null, entity.blockPosition(), MiscContent.sound(MiscContent.SHEARS_SNIP), entity.getSoundSource());
        }
        return dropped;
    }
}
