package com.coolfreeze23.vbparity.systems.core.mixin;

import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GameRules.Value.class)
public interface GameRuleValueInvoker {
    @Invoker("deserialize")
    void vbp$deserialize(String value);
}
