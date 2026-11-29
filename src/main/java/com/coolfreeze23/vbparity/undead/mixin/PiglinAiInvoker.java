package com.coolfreeze23.vbparity.undead.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** HOS-P04: the PiglinAi helpers the native StartHuntingHoglin behaviour calls. */
@Mixin(PiglinAi.class)
public interface PiglinAiInvoker {
    @Invoker("setAngerTarget")
    static void vbp$setAngerTarget(AbstractPiglin piglin, LivingEntity target) {
        throw new AssertionError();
    }

    @Invoker("dontKillAnyMoreHoglinsForAWhile")
    static void vbp$dontKillAnyMoreHoglinsForAWhile(AbstractPiglin piglin) {
        throw new AssertionError();
    }

    @Invoker("broadcastAngerTarget")
    static void vbp$broadcastAngerTarget(AbstractPiglin piglin, LivingEntity target) {
        throw new AssertionError();
    }
}
