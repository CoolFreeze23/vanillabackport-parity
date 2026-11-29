package com.coolfreeze23.vbparity.sulfur.mixin;

import com.coolfreeze23.vbparity.sulfur.TntExplodes;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SULFUR-15: another backport registering the native tnt_explodes rule after the add-on gets the existing key back instead
 * of 1.21.1's "Duplicate game rule registration" crash, so both mods read the same rule.
 */
@Mixin(GameRules.class)
public abstract class GameRulesMixin {
    @SuppressWarnings("unchecked")
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static <T extends GameRules.Value<T>> void vbp$reuseTntExplodes(
        String name, GameRules.Category category, GameRules.Type<T> type, CallbackInfoReturnable<GameRules.Key<T>> cir
    ) {
        GameRules.Key<GameRules.BooleanValue> existing = TntExplodes.key();
        if (existing != null && existing.getId().equals(name) && type.createRule() instanceof GameRules.BooleanValue) {
            cir.setReturnValue((GameRules.Key<T>) (Object) existing);
        }
    }
}
