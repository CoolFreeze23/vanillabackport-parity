package com.coolfreeze23.vbparity.undead.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-Z05: native Zombie.setCanBreakDoors needs only navigation.canNavigateGround() (true for the drowned's amphibious
 * navigation) and sets canOpenDoors on the navigation's node evaluator. 1.21.1 needs a GroundPathNavigation and casts
 * to it, so for a drowned on amphibious navigation (HOS-Z06) the native body runs instead.
 */
@Mixin(Zombie.class)
public abstract class ZombieDrownedDoorsMixin extends Monster {
    protected ZombieDrownedDoorsMixin(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Shadow
    private boolean canBreakDoors;

    @Shadow
    @Final
    private BreakDoorGoal breakDoorGoal;

    @Inject(method = "setCanBreakDoors", at = @At("HEAD"), cancellable = true)
    private void vbp$amphibiousDoors(boolean canBreakDoors, CallbackInfo ci) {
        if (!((Object) this instanceof Drowned) || !(this.getNavigation() instanceof AmphibiousPathNavigation navigation)) {
            return;
        }
        ci.cancel();
        if (this.canBreakDoors != canBreakDoors) {
            this.canBreakDoors = canBreakDoors;
            navigation.getNodeEvaluator().setCanOpenDoors(canBreakDoors);
            if (canBreakDoors) {
                this.goalSelector.addGoal(1, this.breakDoorGoal);
            } else {
                this.goalSelector.removeGoal(this.breakDoorGoal);
            }
        }
    }
}
