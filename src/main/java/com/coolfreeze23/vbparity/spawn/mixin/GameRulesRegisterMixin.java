package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.spawn.SpawnMonstersRule;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Another mod that registers {@code spawn_monsters} after this mod did must not crash on the duplicate: its
 * registration replaces ours, and this mod then reads that rule.
 */
@Mixin(GameRules.class)
public abstract class GameRulesRegisterMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static <T extends GameRules.Value<T>> void vbp$yieldSpawnMonsters(String name, GameRules.Category category, GameRules.Type<T> type,
                                                                              CallbackInfoReturnable<GameRules.Key<T>> cir) {
        if (SpawnMonstersRule.ID.equals(name) && SpawnMonstersRule.registeredByUs()) {
            GameRules.Key<T> key = new GameRules.Key<>(name, category);
            GameRulesAccessor.vbp$types().remove(key);
            GameRulesAccessor.vbp$types().put(key, type);
            SpawnMonstersRule.yieldToOtherMod();
            VBParity.LOG.info("Another mod registered game rule {}; using its registration", name);
            cir.setReturnValue(key);
        }
    }
}
