package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-M03: native Mob.readAdditionalSaveData reads CanPickUpLoot with the default false (piglins: true), so a fox,
 * dolphin, panda or pillager summoned without the key cannot pick up items. 1.21.1 kept the constructor's true.
 * Villagers have their own switch (PAS-VB-08).
 */
@Mixin(Mob.class)
public abstract class MobLootFlagMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void vbp$lootFlagDefaultsFalse(CompoundTag tag, CallbackInfo ci) {
        Object self = this;
        if (!tag.contains("CanPickUpLoot", 1) && !(self instanceof AbstractPiglin) && !(self instanceof Villager)
            && REntity.on(ParityConfig.NATIVE_MOB_DATA)) {
            ((Mob) self).setCanPickUpLoot(false);
        }
    }
}
