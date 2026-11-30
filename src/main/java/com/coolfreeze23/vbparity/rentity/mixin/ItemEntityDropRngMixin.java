package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-P02: native ItemEntity(level, x, y, z, stack) draws its spread velocity from the item's own random after it is
 * built; 1.21.1 draws it from the shared level random, which shifts every later level-random user.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityDropRngMixin {
    @Redirect(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextDouble()D"))
    private static double vbp$noLevelDraw(RandomSource levelRandom) {
        return REntity.on(ParityConfig.NATIVE_RNG_ORDER) ? 0.5 : levelRandom.nextDouble();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private void vbp$ownRandomSpread(Level level, double x, double y, double z, ItemStack stack, CallbackInfo ci) {
        if (REntity.on(ParityConfig.NATIVE_RNG_ORDER)) {
            ItemEntity self = (ItemEntity) (Object) this;
            RandomSource random = self.getRandom();
            self.setDeltaMovement(random.nextDouble() * 0.2 - 0.1, 0.2, random.nextDouble() * 0.2 - 0.1);
        }
    }
}
