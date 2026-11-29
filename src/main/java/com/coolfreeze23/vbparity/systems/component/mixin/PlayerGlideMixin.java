package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeGlide;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native {@code tryToStartFallFlying}: any worn glider starts gliding; an elytra without {@code glider} does not. */
@Mixin(Player.class)
public abstract class PlayerGlideMixin {
    @WrapOperation(method = "tryToStartFallFlying",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;canElytraFly(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean vbp$nativeGlider(ItemStack chest, LivingEntity entity, Operation<Boolean> original) {
        if (original.call(chest, entity) && NativeGlide.elytraAllowed(chest)) {
            return true;
        }
        return NativeGlide.canGlide(entity);
    }
}
