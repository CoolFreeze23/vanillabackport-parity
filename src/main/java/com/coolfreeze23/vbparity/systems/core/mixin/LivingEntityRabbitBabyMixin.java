package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.MobDimensions;
import com.coolfreeze23.vbparity.systems.core.Sw;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Rabbit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-06: native {@code Rabbit.getDefaultDimensions}: a baby rabbit is 0.24 x 0.4 (eye 0.39), not the adult box scaled by 0.5. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityRabbitBabyMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void vbp$babyRabbit(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if ((Object) this instanceof Rabbit rabbit && rabbit.isBaby() && Sw.on(ParityConfig.NATIVE_MOB_DIMENSIONS)) {
            cir.setReturnValue(MobDimensions.BABY_RABBIT);
        }
    }
}
