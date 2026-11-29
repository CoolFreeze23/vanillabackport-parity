package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.TraderLlama;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-RD-05: native trader llamas also target zombies (not zombified piglins) and illagers.
 * PAS-RD-06: native bred foals are persistent, and persistent (name-tagged) trader llamas do not despawn.
 */
@Mixin(TraderLlama.class)
public abstract class TraderLlamaMixin extends Llama {
    protected TraderLlamaMixin(EntityType<? extends Llama> type, Level level) {
        super(type, level);
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void vbp$nativeTargets(CallbackInfo ci) {
        // Goals are made once per llama; the switch is read when the llama is created.
        if (ParityConfig.NATIVE_TRADER_LLAMA_TARGETS.get()) {
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Zombie.class, true,
                target -> target.getType() != EntityType.ZOMBIFIED_PIGLIN));
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, AbstractIllager.class, true));
        }
    }

    @ModifyReturnValue(method = "makeNewLlama", at = @At("RETURN"))
    private Llama vbp$persistentFoal(Llama baby) {
        if (baby != null && ParityConfig.NATIVE_TRADER_LLAMA_PERSISTENCE.get()) {
            baby.setPersistenceRequired();
        }
        return baby;
    }

    @ModifyReturnValue(method = "canDespawn", at = @At("RETURN"))
    private boolean vbp$persistentStays(boolean canDespawn) {
        return canDespawn && !(ParityConfig.NATIVE_TRADER_LLAMA_PERSISTENCE.get() && this.isPersistenceRequired());
    }
}
