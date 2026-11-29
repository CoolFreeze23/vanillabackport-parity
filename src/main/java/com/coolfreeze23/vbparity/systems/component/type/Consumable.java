package com.coolfreeze23.vbparity.systems.component.type;

import com.coolfreeze23.vbparity.systems.component.NativeCodecs;
import com.coolfreeze23.vbparity.systems.component.consume.ConsumeEffect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** Native 26.2 {@code minecraft:consumable}. */
public record Consumable(float consumeSeconds, NativeUseAnimation animation, Holder<SoundEvent> sound, boolean hasConsumeParticles,
                         List<ConsumeEffect> onConsumeEffects) {
    public static final float DEFAULT_CONSUME_SECONDS = 1.6F;
    public static final Codec<Consumable> CODEC = RecordCodecBuilder.create(i -> i.group(
            NativeCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("consume_seconds", 1.6F).forGetter(Consumable::consumeSeconds),
            NativeUseAnimation.CODEC.optionalFieldOf("animation", NativeUseAnimation.EAT).forGetter(Consumable::animation),
            SoundEvent.CODEC.optionalFieldOf("sound", NativeCodecs.holder(SoundEvents.GENERIC_EAT)).forGetter(Consumable::sound),
            Codec.BOOL.optionalFieldOf("has_consume_particles", true).forGetter(Consumable::hasConsumeParticles),
            ConsumeEffect.CODEC.listOf().optionalFieldOf("on_consume_effects", List.of()).forGetter(Consumable::onConsumeEffects))
        .apply(i, Consumable::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Consumable> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT, Consumable::consumeSeconds,
        NativeUseAnimation.STREAM_CODEC.cast(), Consumable::animation,
        SoundEvent.STREAM_CODEC, Consumable::sound,
        ByteBufCodecs.BOOL, Consumable::hasConsumeParticles,
        ConsumeEffect.STREAM_CODEC.apply(ByteBufCodecs.list()), Consumable::onConsumeEffects,
        Consumable::new);

    /** Native {@code onConsume}, minus the final {@code stack.consume}, which the caller does (it differs for 1.21.1 players). */
    public ItemStack onConsume(Level level, LivingEntity user, ItemStack stack) {
        RandomSource random = user.getRandom();
        this.emitParticlesAndSounds(random, user, stack, 16);
        if (user instanceof ServerPlayer serverPlayer) {
            serverPlayer.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
        }
        ConsumableListeners.onConsume(level, user, stack, this);
        if (!level.isClientSide()) {
            this.onConsumeEffects.forEach(action -> action.apply(level, stack, user));
        }
        user.gameEvent(this.animation == NativeUseAnimation.DRINK ? GameEvent.DRINK : GameEvent.EAT);
        stack.consume(1, user);
        return stack;
    }

    public boolean canConsume(LivingEntity user, ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null && user instanceof Player player ? player.canEat(food.canAlwaysEat()) : true;
    }

    public int consumeTicks() {
        return (int) (this.consumeSeconds * 20.0F);
    }

    public void emitParticlesAndSounds(RandomSource random, LivingEntity user, ItemStack stack, int particleCount) {
        float eatVolume = random.nextBoolean() ? 0.5F : 1.0F;
        float eatPitch = (float) random.triangle(1.0F, 0.2F);
        float drinkVolume = 0.5F;
        float drinkPitch = Mth.randomBetween(random, 0.9F, 1.0F);
        float volume = this.animation == NativeUseAnimation.DRINK ? drinkVolume : eatVolume;
        float pitch = this.animation == NativeUseAnimation.DRINK ? drinkPitch : eatPitch;
        if (this.hasConsumeParticles) {
            ConsumableListeners.spawnItemParticles(user, stack, particleCount);
        }
        user.playSound(this.sound.value(), volume, pitch);
    }

    public boolean shouldEmitParticlesAndSounds(int useItemRemainingTicks) {
        int usedFor = this.consumeTicks() - useItemRemainingTicks;
        int wait = (int) (this.consumeTicks() * 0.21875F);
        return usedFor > wait && useItemRemainingTicks % 4 == 0;
    }
}
