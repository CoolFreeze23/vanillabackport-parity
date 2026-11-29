package com.coolfreeze23.vbparity.systems.component.type;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.mixin.LivingEntityInvoker;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.Level;

/**
 * Native 26.2 {@code ConsumableListener}s, in data-component registration order: food, potion contents (with
 * {@code potion_duration_scale}), suspicious stew effects, ominous bottle amplifier.
 */
public final class ConsumableListeners {
    private ConsumableListeners() {
    }

    public static void onConsume(Level level, LivingEntity user, ItemStack stack, Consumable consumable) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null) {
            RandomSource random = user.getRandom();
            level.playSound(null, user.getX(), user.getY(), user.getZ(), consumable.sound().value(), SoundSource.NEUTRAL, 1.0F,
                (float) random.triangle(1.0F, 0.4F));
            if (user instanceof Player player) {
                player.getFoodData().eat(food);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F,
                    Mth.randomBetween(random, 0.9F, 1.0F));
            }
        }
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null) {
            applyPotion(potion, user, NativeComponents.potionDurationScale(stack));
        }
        SuspiciousStewEffects stew = stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (stew != null) {
            for (SuspiciousStewEffects.Entry effect : stew.effects()) {
                user.addEffect(effect.createEffectInstance());
            }
        }
        Integer ominous = stack.get(DataComponents.OMINOUS_BOTTLE_AMPLIFIER);
        if (ominous != null) {
            user.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 120000, ominous, false, false, true));
        }
    }

    /** Native {@code PotionContents.applyToLivingEntity(entity, durationScale)}. */
    public static void applyPotion(PotionContents potion, LivingEntity entity, float durationScale) {
        if (entity.level() instanceof ServerLevel) {
            Player player = entity instanceof Player p ? p : null;
            potion.forEachEffect(effect -> {
                MobEffectInstance scaled = scaled(effect, durationScale);
                if (scaled.getEffect().value().isInstantenous()) {
                    scaled.getEffect().value().applyInstantenousEffect(player, player, entity, scaled.getAmplifier(), 1.0);
                } else {
                    entity.addEffect(scaled);
                }
            });
        }
    }

    /** Native {@code MobEffectInstance.withScaledDuration}. */
    public static MobEffectInstance scaled(MobEffectInstance effect, float scale) {
        if (scale == 1.0F || effect.isInfiniteDuration() || effect.getDuration() == 0) {
            return new MobEffectInstance(effect);
        }
        int duration = Math.max(Mth.floor(effect.getDuration() * scale), 1);
        return new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(),
            effect.showIcon());
    }

    public static void spawnItemParticles(LivingEntity user, ItemStack stack, int count) {
        ((LivingEntityInvoker) user).vbp$spawnItemParticles(stack, count);
    }
}
