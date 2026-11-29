package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.ChargedCreeperHeads;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Makes the damage source of a death visible to {@code killedEntity} (native passes it; 1.21.1 doesn't). Always calls the original. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDieMixin {
    @WrapMethod(method = "die")
    private void vbp$rememberSource(DamageSource source, Operation<Void> original) {
        DamageSource previous = ChargedCreeperHeads.dyingSource;
        ChargedCreeperHeads.dyingSource = source;
        try {
            original.call(source);
        } finally {
            ChargedCreeperHeads.dyingSource = previous;
        }
    }
}
