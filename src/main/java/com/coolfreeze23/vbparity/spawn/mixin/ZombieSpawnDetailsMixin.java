package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.spawn.ZombieReinforcementAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native 26.2 zombie spawn details (tech-spawning N1, N2):
 * <ul>
 * <li>Reinforcements are {@code this.getType().create(level, REINFORCEMENT)} (husks call husks, zombie villagers call
 * zombie villagers), and the liquid test is skipped for types that can spawn in liquids (drowned). 1.21.1 always
 * creates a plain {@code new Zombie(level)}.</li>
 * <li>A leader zombie ({@code handleAttributes}, chance 0.05 × special) is healed to its new maximum health, except for
 * conversions. 1.21.1 leaves it at 20 of up to 80.</li>
 * </ul>
 */
@Mixin(Zombie.class)
public abstract class ZombieSpawnDetailsMixin implements ZombieReinforcementAccess {
    @Unique
    private static final ThreadLocal<int[]> VBP$HEAL_LEADER = ThreadLocal.withInitial(() -> new int[1]);

    @Unique
    private Zombie vbp$reinforcement;

    @Override
    public Zombie vbp$lastReinforcement() {
        return this.vbp$reinforcement;
    }

    @WrapOperation(method = "hurt", at = @At(value = "NEW", target = "(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/monster/Zombie;"))
    private Zombie vbp$reinforcementOfOwnType(Level level, Operation<Zombie> original) {
        Zombie reinforcement = null;
        if (ParityConfig.NATIVE_SPAWN_DETAILS.get()) {
            EntityType<?> type = ((Zombie) (Object) this).getType();
            if (type.create(level) instanceof Zombie zombie) {
                reinforcement = zombie;
            }
        }
        if (reinforcement == null) {
            reinforcement = original.call(level);
        }
        this.vbp$reinforcement = reinforcement;
        return reinforcement;
    }

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;containsAnyLiquid(Lnet/minecraft/world/phys/AABB;)Z"))
    private boolean vbp$drownedIgnoreLiquid(Level level, AABB box, Operation<Boolean> original) {
        if (this.vbp$reinforcement instanceof Drowned && ParityConfig.NATIVE_SPAWN_DETAILS.get()) {
            return false;
        }
        return original.call(level, box);
    }

    @WrapOperation(method = "finalizeSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Zombie;handleAttributes(F)V"))
    private void vbp$markLeaderHeal(Zombie zombie, float difficulty, Operation<Void> original, @Local(argsOnly = true) MobSpawnType reason) {
        boolean heal = reason != MobSpawnType.CONVERSION;
        if (heal) {
            VBP$HEAL_LEADER.get()[0]++;
        }
        try {
            original.call(zombie, difficulty);
        } finally {
            if (heal) {
                VBP$HEAL_LEADER.get()[0]--;
            }
        }
    }

    @Inject(method = "handleAttributes", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Zombie;setCanBreakDoors(Z)V"))
    private void vbp$healLeader(float difficulty, CallbackInfo ci) {
        if (VBP$HEAL_LEADER.get()[0] > 0 && ParityConfig.NATIVE_SPAWN_DETAILS.get()) {
            Zombie self = (Zombie) (Object) this;
            self.setHealth(self.getMaxHealth());
        }
    }
}
