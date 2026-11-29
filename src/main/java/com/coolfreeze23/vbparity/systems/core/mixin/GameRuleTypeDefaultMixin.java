package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-12: new worlds start with {@code players_nether_portal_creative_delay} 0 (1.21.1: 1). Only fresh rule objects are
 * changed; a world's saved value still loads over it.
 */
@Mixin(GameRules.Type.class)
public abstract class GameRuleTypeDefaultMixin {
    @ModifyReturnValue(method = "createRule", at = @At("RETURN"))
    private GameRules.Value<?> vbp$nativeCreativeDelay(GameRules.Value<?> rule) {
        if (rule instanceof GameRules.IntegerValue value
            && (Object) this == GameRulesTypesAccessor.vbp$types().get(GameRules.RULE_PLAYERS_NETHER_PORTAL_CREATIVE_DELAY)
            && com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_PORTAL_CREATIVE_DELAY)) {
            value.set(0, null);
        }
        return rule;
    }
}
