package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-FA-13: natively the saddle is guaranteed equipment, dropped only while doMobLoot is on, after one
 * {@code random.nextFloat() < 2.0F} drop-chance draw.
 */
@Mixin(Strider.class)
public abstract class StriderSaddleDropMixin {
    @WrapWithCondition(method = "dropEquipment", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Strider;spawnAtLocation(Lnet/minecraft/world/level/ItemLike;)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private boolean vbp$saddleNeedsMobLoot(Strider self, ItemLike item) {
        if (!ParityConfig.NATIVE_SADDLE_DROP.get()) {
            return true;
        }
        self.getRandom().nextFloat();
        return self.level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }
}
