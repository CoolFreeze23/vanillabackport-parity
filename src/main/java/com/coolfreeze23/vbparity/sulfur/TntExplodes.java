package com.coolfreeze23.vbparity.sulfur;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * SULFUR-15. The current game's {@code tnt_explodes} gamerule (category MISC, default true). It gates TNT blocks, primed
 * TNT, TNT minecarts, the TNT dispenser behaviour and sulfur cube fuses and explosions, as natively.
 * <p>
 * It is registered from common setup when {@code native_gamerules} is on. If another mod already registered a boolean rule
 * with the native id or the 1.21.4-style {@code tntExplodes} name, that rule is used instead; a later registration of the
 * native id gets this key back (GameRulesMixin) instead of a duplicate-registration crash.
 */
public final class TntExplodes {
    public static final String NAME = "tnt_explodes";
    private static final String LEGACY_NAME = "tntExplodes";
    @Nullable
    private static volatile GameRules.Key<GameRules.BooleanValue> key;

    private TntExplodes() {
    }

    @Nullable
    public static GameRules.Key<GameRules.BooleanValue> key() {
        return key;
    }

    static synchronized void register() {
        if (key != null || !ParityConfig.NATIVE_GAMERULES.get()) {
            return;
        }
        GameRules.Key<GameRules.BooleanValue>[] found = existing();
        if (found[0] != null) {
            key = found[0];
            VBParity.LOG.info("Using the existing {} gamerule", found[0].getId());
        } else {
            key = GameRules.register(NAME, GameRules.Category.MISC, GameRules.BooleanValue.create(true));
        }
    }

    @SuppressWarnings("unchecked")
    private static GameRules.Key<GameRules.BooleanValue>[] existing() {
        GameRules.Key<GameRules.BooleanValue>[] found = new GameRules.Key[2];
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> k, GameRules.Type<GameRules.BooleanValue> type) {
                if (k.getId().equals(NAME)) {
                    found[0] = k;
                } else if (k.getId().equals(LEGACY_NAME) && found[1] == null) {
                    found[1] = k;
                }
            }
        });
        if (found[0] == null) {
            found[0] = found[1];
        }
        return found;
    }

    /** Native {@code level.getGameRules().get(TNT_EXPLODES)} for a server level; true on the client and with the switch off. */
    public static boolean explodes(Level level) {
        GameRules.Key<GameRules.BooleanValue> k = key;
        if (k == null || !(level instanceof ServerLevel server) || !ParityConfig.NATIVE_GAMERULES.get()) {
            return true;
        }
        return server.getGameRules().getBoolean(k);
    }

    /** Native {@code level instanceof ServerLevel && !rule}: the "TNT is disabled" branches. */
    public static boolean disabled(Level level) {
        return level instanceof ServerLevel && !explodes(level);
    }
}
