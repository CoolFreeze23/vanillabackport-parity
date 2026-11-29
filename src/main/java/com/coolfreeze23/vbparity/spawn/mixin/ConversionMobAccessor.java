package com.coolfreeze23.vbparity.spawn.mixin;

import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Mob.class)
public interface ConversionMobAccessor {
    @Invoker("getEquipmentDropChance")
    float vbp$getEquipmentDropChance(EquipmentSlot slot);

    @Invoker("populateDefaultEquipmentSlots")
    void vbp$populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty);
}
