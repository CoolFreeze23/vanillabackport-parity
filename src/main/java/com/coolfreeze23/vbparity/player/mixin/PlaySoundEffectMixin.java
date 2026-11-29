package com.coolfreeze23.vbparity.player.mixin;

import com.google.common.collect.MapMaker;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.FloatProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import net.minecraft.world.item.enchantment.effects.PlaySoundEffect;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VP-EN10, play_sound: the current game's "sound" field is a single sound or a list (up to 255), and the sound played is
 * {@code list[clamp(level - 1, 0, size - 1)]}. 1.21.1's record holds one sound, so a list decodes to its first entry and
 * the whole list is remembered for that effect (encoding writes the first sound).
 */
@Mixin(PlaySoundEffect.class)
public abstract class PlaySoundEffectMixin {
    @Unique
    private static final ThreadLocal<List<Holder<SoundEvent>>> VBP_PENDING = new ThreadLocal<>();
    @Unique
    private static final Map<PlaySoundEffect, List<Holder<SoundEvent>>> VBP_LISTS = new MapMaker().weakKeys().makeMap();

    @Shadow
    @Final
    private FloatProvider volume;
    @Shadow
    @Final
    private FloatProvider pitch;

    @ModifyExpressionValue(method = "lambda$static$0", at = @At(value = "FIELD", target = "Lnet/minecraft/sounds/SoundEvent;CODEC:Lcom/mojang/serialization/Codec;"))
    private static Codec<Holder<SoundEvent>> vbp$soundList(Codec<Holder<SoundEvent>> single) {
        Codec<List<Holder<SoundEvent>>> list = Codec.either(single, single.listOf(1, 255))
            .xmap(e -> e.map(List::of, l -> l), l -> l.size() == 1 ? Either.left(l.getFirst()) : Either.right(l));
        return list.flatXmap(l -> {
            if (l.isEmpty()) {
                return DataResult.error(() -> "empty sound list");
            }
            VBP_PENDING.set(l.size() > 1 ? List.copyOf(l) : null);
            return DataResult.success(l.getFirst());
        }, h -> DataResult.success(List.of(h)));
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$rememberList(Holder<SoundEvent> sound, FloatProvider volume, FloatProvider pitch, CallbackInfo ci) {
        List<Holder<SoundEvent>> pending = VBP_PENDING.get();
        VBP_PENDING.remove();
        if (pending != null && pending.getFirst() == sound) {
            VBP_LISTS.put((PlaySoundEffect) (Object) this, pending);
        }
    }

    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private void vbp$perLevelSound(ServerLevel level, int enchantmentLevel, EnchantedItemInUse item, Entity entity, Vec3 origin, CallbackInfo ci) {
        List<Holder<SoundEvent>> sounds = VBP_LISTS.get((PlaySoundEffect) (Object) this);
        if (sounds == null) {
            return;
        }
        ci.cancel();
        RandomSource random = entity.getRandom();
        if (!entity.isSilent()) {
            Holder<SoundEvent> sound = sounds.get(Mth.clamp(enchantmentLevel - 1, 0, sounds.size() - 1));
            level.playSound(null, origin.x(), origin.y(), origin.z(), sound, entity.getSoundSource(), this.volume.sample(random), this.pitch.sample(random));
        }
    }
}
