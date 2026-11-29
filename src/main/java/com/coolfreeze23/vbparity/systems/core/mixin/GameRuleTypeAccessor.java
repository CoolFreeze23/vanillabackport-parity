package com.coolfreeze23.vbparity.systems.core.mixin;

import com.mojang.brigadier.arguments.ArgumentType;
import java.util.function.Supplier;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRules.Type.class)
public interface GameRuleTypeAccessor {
    @Accessor("argument")
    Supplier<ArgumentType<?>> vbp$argument();

    @Mutable
    @Accessor("argument")
    void vbp$setArgument(Supplier<ArgumentType<?>> argument);
}
