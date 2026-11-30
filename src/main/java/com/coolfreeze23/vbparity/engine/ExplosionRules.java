package com.coolfreeze23.vbparity.engine;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/** Native {@code ServerExplosion.shouldAffectBlocklikeEntities} on the 1.21.1 Explosion. */
public final class ExplosionRules {
    private ExplosionRules() {
    }

    /**
     * {@code mobGriefing ? notWindCharge : blockInteraction.shouldAffectBlocklikeEntities() && notWindCharge}, where the block
     * interaction affects block-like entities for DESTROY and DESTROY_WITH_DECAY (not KEEP or TRIGGER_BLOCK).
     */
    public static boolean affectsBlocklike(Explosion explosion, Level level) {
        Entity source = explosion.getDirectSourceEntity();
        boolean notWindCharge = source == null || source.getType() != EntityType.WIND_CHARGE && source.getType() != EntityType.BREEZE_WIND_CHARGE;
        boolean griefing = level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        Explosion.BlockInteraction interaction = explosion.getBlockInteraction();
        boolean destroys = interaction == Explosion.BlockInteraction.DESTROY || interaction == Explosion.BlockInteraction.DESTROY_WITH_DECAY;
        return griefing ? notWindCharge : destroys && notWindCharge;
    }
}
