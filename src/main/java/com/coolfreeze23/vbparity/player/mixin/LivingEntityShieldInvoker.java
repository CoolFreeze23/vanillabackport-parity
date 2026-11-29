package com.coolfreeze23.vbparity.player.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityShieldInvoker {
    @Invoker("hurtCurrentlyUsedShield")
    void vbp$hurtCurrentlyUsedShield(float damage);

    @Invoker("blockUsingShield")
    void vbp$blockUsingShield(LivingEntity attacker);
}
