package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** PAS-DS-06: native baby boxes for the classes that declare getDefaultDimensions in 1.21.1. */
@Mixin({Camel.class, Goat.class, Horse.class, SkeletonHorse.class, Llama.class, AbstractChestedHorse.class, Fox.class, Panda.class})
public abstract class BabyDimensionsMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeBaby(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EntityDimensions baby = NativeBabyDimensions.baby((LivingEntity) (Object) this, pose);
        if (baby != null) {
            cir.setReturnValue(baby);
        }
    }
}
