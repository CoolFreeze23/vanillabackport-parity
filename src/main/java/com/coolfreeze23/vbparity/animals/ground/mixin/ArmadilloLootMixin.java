package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.GiftLoot;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-BE-01: native shedding: the timer counts down for babies too, the drop needs an adult and doMobLoot, comes from
 * gameplay/armadillo_shed, and the sound and event fire only when something dropped.
 * PAS-DS-11: brushing drops from brush/armadillo (native order: drop, sound, event; server only).
 */
@Mixin(Armadillo.class)
public abstract class ArmadilloLootMixin extends Animal {
    @Shadow
    private int scuteTime;

    protected ArmadilloLootMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Shadow
    private int pickNextScuteDropTime() {
        throw new AssertionError();
    }

    @WrapOperation(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/armadillo/Armadillo;isAlive()Z"))
    private boolean vbp$nativeShedding(Armadillo self, Operation<Boolean> original) {
        if (!ParityConfig.NATIVE_ARMADILLO_SHEDDING.get()) {
            return original.call(self);
        }
        ServerLevel level = (ServerLevel) this.level();
        if (original.call(self) && --this.scuteTime <= 0 && !this.isBaby() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            if (GiftLoot.drop(level, this, GiftLoot.ARMADILLO_SHED, stack -> this.spawnAtLocation(stack))) {
                this.playSound(SoundEvents.ARMADILLO_SCUTE_DROP, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
                this.gameEvent(GameEvent.ENTITY_PLACE);
            }
            this.scuteTime = this.pickNextScuteDropTime();
        }
        return false;
    }

    @Inject(method = "brushOffScute", at = @At("HEAD"), cancellable = true)
    private void vbp$brushLoot(CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_GIFT_LOOT.get()) {
            return;
        }
        if (this.isBaby()) {
            cir.setReturnValue(false);
            return;
        }
        if (this.level() instanceof ServerLevel level) {
            GiftLoot.drop(level, this, GiftLoot.ARMADILLO_BRUSH, stack -> this.spawnAtLocation(stack));
            this.playSound(SoundEvents.ARMADILLO_BRUSH);
            this.gameEvent(GameEvent.ENTITY_INTERACT);
        }
        cir.setReturnValue(true);
    }
}
