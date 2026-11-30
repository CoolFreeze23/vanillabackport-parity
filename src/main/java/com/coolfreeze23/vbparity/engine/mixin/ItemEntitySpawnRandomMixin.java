package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ENG-A09: native {@code ItemEntity(Level, x, y, z, stack)} draws the initial motion from the item's own random source
 * after its position and stack are set; 1.21.1 draws it from the level random before the delegate constructor runs.
 * The level draws are replaced by 0.5 (0.5 * 0.2 - 0.1 = 0) and the native motion is set at the end.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntitySpawnRandomMixin extends net.minecraft.world.entity.Entity {
    protected ItemEntitySpawnRandomMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Unique
    private static boolean vbp$on() {
        return ParityConfig.nativeItemSpawnRandom();
    }

    @Redirect(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextDouble()D"))
    private static double vbp$noLevelDraw(RandomSource random) {
        return vbp$on() ? 0.5 : random.nextDouble();
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/Level;DDDLnet/minecraft/world/item/ItemStack;)V", at = @At("TAIL"))
    private void vbp$entityRandomMotion(Level level, double x, double y, double z, ItemStack stack, CallbackInfo ci) {
        if (vbp$on()) {
            this.setDeltaMovement(this.random.nextDouble() * 0.2 - 0.1, 0.2, this.random.nextDouble() * 0.2 - 0.1);
        }
    }
}
