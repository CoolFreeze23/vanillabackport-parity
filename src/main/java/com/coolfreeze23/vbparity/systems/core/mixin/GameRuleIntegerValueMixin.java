package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeRules;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SYS-17: a saved integer rule outside the current game's range loads clamped into it, as the current game's fixer does. */
@Mixin(GameRules.IntegerValue.class)
public abstract class GameRuleIntegerValueMixin extends GameRules.Value<GameRules.IntegerValue> {
    @Shadow
    private int value;

    private GameRuleIntegerValueMixin(GameRules.Type<GameRules.IntegerValue> type) {
        super(type);
    }

    @Inject(method = "deserialize", at = @At("TAIL"))
    private void vbp$clamp(String text, CallbackInfo ci) {
        int[] bounds = NativeRules.bounds(this.type);
        if (bounds != null && com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_GAMERULE_IDS)) {
            this.value = Mth.clamp(this.value, bounds[0], bounds[1]);
        }
    }
}
