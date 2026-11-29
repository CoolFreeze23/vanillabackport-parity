package com.coolfreeze23.vbparity.undead.mixin;

import com.blackgear.vanillabackport.core.data.tags.ModItemTags;
import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-Z09: native baby zombies, husks, drowned and zombie villagers have their own 0.49 x 0.98 box, eye height and seat
 * (1.21.1: the adult box halved). HOS-Z12: a riding baby refuses every #eggs item (VB's blue and brown eggs too), not
 * only the plain egg.
 */
@Mixin(Zombie.class)
public abstract class ZombieBabyMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBaby(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EntityDimensions dimensions = NativeBabyDimensions.of((Zombie) (Object) this);
        if (dimensions != null) {
            cir.setReturnValue(dimensions);
        }
    }

    @WrapOperation(method = "canHoldItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean vbp$anyEgg(ItemStack stack, Item egg, Operation<Boolean> original) {
        return original.call(stack, egg) || stack.is(ModItemTags.EGGS);
    }
}
