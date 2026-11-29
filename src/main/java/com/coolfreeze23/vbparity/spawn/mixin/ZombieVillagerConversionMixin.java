package com.coolfreeze23.vbparity.spawn.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * SPAWN-13: native villager → zombie villager conversion ({@code Zombie.convertVillagerToZombieVillager}) uses
 * {@code ConversionParams.single(villager, true, true)}: the villager's equipment (with drop chances) and its
 * {@code canPickUpLoot} carry over, and {@code Zombie.finalizeSpawn} skips the loot-pickup roll and the equipment and
 * enchantment rolls for {@code CONVERSION}. 1.21.1 converts without the inventory and rolls all three, so a
 * converted zombie villager could arrive with armour, a weapon (VB's iron spear among them) and no loot pickup.
 * The door-breaking float, the Halloween roll and the attributes are drawn in the same order as native.
 */
@Mixin(Zombie.class)
public abstract class ZombieVillagerConversionMixin {
    @ModifyArg(
        method = "killedEntity",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/npc/Villager;convertTo(Lnet/minecraft/world/entity/EntityType;Z)Lnet/minecraft/world/entity/Mob;"),
        index = 1
    )
    private boolean vbp$keepVillagerInventory(boolean transferInventory) {
        return transferInventory || ParityConfig.NATIVE_ZOMBIE_VILLAGER_CONVERSION.get();
    }

    @WrapWithCondition(method = "finalizeSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Zombie;setCanPickUpLoot(Z)V"))
    private boolean vbp$noLootRollOnConversion(Zombie zombie, boolean canPickUp, @Local(argsOnly = true) MobSpawnType reason) {
        return !vbp$nativeConversion(reason);
    }

    @WrapWithCondition(method = "finalizeSpawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/monster/Zombie;populateDefaultEquipmentSlots(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/DifficultyInstance;)V"))
    private boolean vbp$noEquipmentOnConversion(Zombie zombie, RandomSource random, DifficultyInstance difficulty,
                                                @Local(argsOnly = true) MobSpawnType reason) {
        return !vbp$nativeConversion(reason);
    }

    @WrapWithCondition(method = "finalizeSpawn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/monster/Zombie;populateDefaultEquipmentEnchantments(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/DifficultyInstance;)V"))
    private boolean vbp$noEnchantmentsOnConversion(Zombie zombie, ServerLevelAccessor level, RandomSource random, DifficultyInstance difficulty,
                                                   @Local(argsOnly = true) MobSpawnType reason) {
        return !vbp$nativeConversion(reason);
    }

    @org.spongepowered.asm.mixin.Unique
    private static boolean vbp$nativeConversion(MobSpawnType reason) {
        return reason == MobSpawnType.CONVERSION && ParityConfig.NATIVE_ZOMBIE_VILLAGER_CONVERSION.get();
    }
}
