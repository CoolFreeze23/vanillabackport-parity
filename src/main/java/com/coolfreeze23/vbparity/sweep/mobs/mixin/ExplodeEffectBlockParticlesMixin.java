package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.sweep.mobs.ExplosionBlockParticles;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.MapCodec;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.ExplodeEffect;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** VP-EN10: the native {@code block_particles} field of the explode enchantment effect (see {@link ExplosionBlockParticles}). */
@Mixin(ExplodeEffect.class)
public abstract class ExplodeEffectBlockParticlesMixin {
    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/codecs/RecordCodecBuilder;mapCodec(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<ExplodeEffect> vbp$blockParticlesField(Function<?, ?> builder, Operation<MapCodec<ExplodeEffect>> original) {
        return ExplosionBlockParticles.withBlockParticles(original.call(builder));
    }

    @Inject(method = "apply", at = @At("HEAD"))
    private void vbp$useBlockParticles(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position, CallbackInfo ci) {
        ExplosionBlockParticles.CURRENT.set(ExplosionBlockParticles.of((ExplodeEffect) (Object) this));
    }

    @Inject(method = "apply", at = @At("RETURN"))
    private void vbp$done(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 position, CallbackInfo ci) {
        ExplosionBlockParticles.CURRENT.remove();
    }
}
