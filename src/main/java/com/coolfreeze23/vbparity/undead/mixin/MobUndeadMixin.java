package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.mayhem.MayhemParity;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mob hooks of the native zombie and hoglin families.
 * <ul>
 * <li>HOS-Z11: native Zombie.onOffspringSpawnedFromEgg lets the baby pick up loot with chance 0.55 x the local special
 * multiplier, drawn from the parent's random (1.21.1: never).</li>
 * <li>HOS-P11: native Zoglin.finalizeSpawn makes 20% babies (level random, before Mob's draws).</li>
 * <li>HOS-S02: native Mob.requiresCustomPersistence is isPassenger() || isLeashed(), so a leashed mob never
 * despawns.</li>
 * </ul>
 */
@Mixin(Mob.class)
public abstract class MobUndeadMixin {
    @Inject(method = "onOffspringSpawnedFromEgg", at = @At("HEAD"))
    private void vbp$eggBabyLoot(Player player, Mob child, CallbackInfo ci) {
        if ((Object) this instanceof Zombie zombie && zombie.level() instanceof ServerLevel level
            && UndeadParity.on(ParityConfig.NATIVE_SPAWN_DETAILS)) {
            float special = level.getCurrentDifficultyAt(child.blockPosition()).getSpecialMultiplier();
            child.setCanPickUpLoot(zombie.getRandom().nextFloat() < 0.55F * special);
        }
    }

    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void vbp$zoglinBabies(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData data,
                                  CallbackInfoReturnable<SpawnGroupData> cir) {
        if ((Object) this instanceof Zoglin zoglin && UndeadParity.on(ParityConfig.NATIVE_ZOGLIN_BABIES) && level.getRandom().nextFloat() < 0.2F) {
            zoglin.setBaby(true);
        }
    }

    @Inject(method = "requiresCustomPersistence", at = @At("RETURN"), cancellable = true)
    private void vbp$leashedStays(CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob) (Object) this;
        // SPAWN-09: the VanillaBackport mounts always (VB content); every other mob while native_leash_persistence is on.
        if (!cir.getReturnValueZ() && self.isLeashed() && (MayhemParity.isVbMount(self) || UndeadParity.on(ParityConfig.NATIVE_LEASH_PERSISTENCE))) {
            cir.setReturnValue(true);
        }
    }
}
