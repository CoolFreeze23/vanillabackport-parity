package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-TW03: the current game's CrossbowItem.onUseTick loads the crossbow (and plays loading_end) on the tick the charge
 * is full, while the button is still held. The release path then finds it charged and does nothing.
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {
    @Shadow
    private static boolean tryLoadProjectiles(LivingEntity shooter, ItemStack crossbow) {
        throw new AssertionError();
    }

    @Shadow
    abstract CrossbowItem.ChargingSounds getChargingSounds(ItemStack stack);

    @Inject(method = "onUseTick", at = @At("TAIL"))
    private void vbp$loadAtFullCharge(Level level, LivingEntity entity, ItemStack stack, int count, CallbackInfo ci) {
        if (level.isClientSide || !ParityConfig.NATIVE_CROSSBOW_LOADING.get()) {
            return;
        }
        float power = (float) (stack.getUseDuration(entity) - count) / (float) CrossbowItem.getChargeDuration(stack, entity);
        if (power >= 1.0F && !CrossbowItem.isCharged(stack) && tryLoadProjectiles(entity, stack)) {
            this.getChargingSounds(stack).end().ifPresent(sound -> level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                sound.value(), entity.getSoundSource(), 1.0F, 1.0F / (level.getRandom().nextFloat() * 0.5F + 1.0F) + 0.2F));
        }
    }
}
