package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PotionScale;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** VP-ME03: a lingering potion's cloud takes the item's duration scale (0.25), as the current game's applyComponentsFromItemStack does. */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionCloudMixin {
    @WrapOperation(method = "makeAreaOfEffectCloud", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean vbp$cloudScale(Level level, Entity cloud, Operation<Boolean> original) {
        if (ParityConfig.NATIVE_POTION_DURATION_SCALE.get() && cloud instanceof AreaEffectCloud) {
            ((PotionScale.CloudScale) cloud).vbp$setPotionDurationScale(PotionScale.of(((ThrownPotion) (Object) this).getItem()));
        }
        return original.call(level, cloud);
    }
}
