package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native JukeboxBlockEntity.popOutTheItem.
 * Trace E-NEW-2 (native_rng_order): the disc spawns with Vec3.offsetRandomXZ (fixed height, two draws).
 * Trace E-NEW-1 (native_block_update_order): every eject runs onSongChanged (neighbour and comparator update), also
 * when the song had already ended.
 */
@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxNativeMixin {
    @Shadow
    public abstract void onSongChanged();

    @WrapOperation(method = "popOutTheItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/phys/Vec3;offsetRandom(Lnet/minecraft/util/RandomSource;F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$offsetRandomXZ(Vec3 vec, RandomSource random, float factor, Operation<Vec3> original) {
        if (!ParityConfig.NATIVE_RNG_ORDER.get()) {
            return original.call(vec, random, factor);
        }
        return vec.add((random.nextFloat() - 0.5F) * factor, 0.0, (random.nextFloat() - 0.5F) * factor);
    }

    @Inject(method = "popOutTheItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", shift = At.Shift.AFTER))
    private void vbp$updateAfterEject(CallbackInfo ci) {
        if (ParityConfig.NATIVE_BLOCK_UPDATE_ORDER.get()) {
            this.onSongChanged();
        }
    }
}
