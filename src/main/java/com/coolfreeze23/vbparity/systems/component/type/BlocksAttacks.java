package com.coolfreeze23.vbparity.systems.component.type;

import com.coolfreeze23.vbparity.systems.component.NativeCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Native 26.2 {@code minecraft:blocks_attacks}. */
public record BlocksAttacks(
    float blockDelaySeconds,
    float disableCooldownScale,
    List<DamageReduction> damageReductions,
    ItemDamageFunction itemDamage,
    Optional<HolderSet<DamageType>> bypassedBy,
    Optional<Holder<SoundEvent>> blockSound,
    Optional<Holder<SoundEvent>> disableSound
) {
    public static final Codec<BlocksAttacks> CODEC = RecordCodecBuilder.create(i -> i.group(
            NativeCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("block_delay_seconds", 0.0F).forGetter(BlocksAttacks::blockDelaySeconds),
            NativeCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("disable_cooldown_scale", 1.0F).forGetter(BlocksAttacks::disableCooldownScale),
            DamageReduction.CODEC.listOf()
                .optionalFieldOf("damage_reductions", List.of(new DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)))
                .forGetter(BlocksAttacks::damageReductions),
            ItemDamageFunction.CODEC.optionalFieldOf("item_damage", ItemDamageFunction.DEFAULT).forGetter(BlocksAttacks::itemDamage),
            RegistryCodecs.homogeneousList(Registries.DAMAGE_TYPE).optionalFieldOf("bypassed_by").forGetter(BlocksAttacks::bypassedBy),
            SoundEvent.CODEC.optionalFieldOf("block_sound").forGetter(BlocksAttacks::blockSound),
            SoundEvent.CODEC.optionalFieldOf("disabled_sound").forGetter(BlocksAttacks::disableSound))
        .apply(i, BlocksAttacks::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, BlocksAttacks> STREAM_CODEC = StreamCodec.of(
        (buf, b) -> {
            buf.writeFloat(b.blockDelaySeconds);
            buf.writeFloat(b.disableCooldownScale);
            DamageReduction.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, b.damageReductions);
            ItemDamageFunction.STREAM_CODEC.encode(buf, b.itemDamage);
            ByteBufCodecs.holderSet(Registries.DAMAGE_TYPE).apply(ByteBufCodecs::optional).encode(buf, b.bypassedBy);
            SoundEvent.STREAM_CODEC.apply(ByteBufCodecs::optional).encode(buf, b.blockSound);
            SoundEvent.STREAM_CODEC.apply(ByteBufCodecs::optional).encode(buf, b.disableSound);
        },
        buf -> new BlocksAttacks(buf.readFloat(), buf.readFloat(),
            DamageReduction.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
            ItemDamageFunction.STREAM_CODEC.decode(buf),
            ByteBufCodecs.holderSet(Registries.DAMAGE_TYPE).apply(ByteBufCodecs::optional).decode(buf),
            SoundEvent.STREAM_CODEC.apply(ByteBufCodecs::optional).decode(buf),
            SoundEvent.STREAM_CODEC.apply(ByteBufCodecs::optional).decode(buf)));

    public void onBlocked(ServerLevel level, LivingEntity user) {
        this.blockSound.ifPresent(sound -> level.playSound(null, user.getX(), user.getY(), user.getZ(), sound, user.getSoundSource(), 1.0F,
            0.8F + level.getRandom().nextFloat() * 0.4F));
    }

    public void disable(ServerLevel level, LivingEntity user, float baseSeconds, ItemStack blockingWith) {
        int ticks = this.disableBlockingForTicks(baseSeconds);
        if (ticks > 0) {
            if (user instanceof Player player) {
                CooldownGroups.addCooldown(player, blockingWith, ticks);
            }
            user.stopUsingItem();
            this.disableSound.ifPresent(sound -> level.playSound(null, user.getX(), user.getY(), user.getZ(), sound, user.getSoundSource(), 0.8F,
                0.8F + level.getRandom().nextFloat() * 0.4F));
        }
    }

    public void hurtBlockingItem(Level level, ItemStack item, LivingEntity user, InteractionHand hand, float damage) {
        if (user instanceof Player player) {
            if (!level.isClientSide()) {
                player.awardStat(Stats.ITEM_USED.get(item.getItem()));
            }
            int itemDamage = this.itemDamage.apply(damage);
            if (itemDamage > 0) {
                item.hurtAndBreak(itemDamage, user, LivingEntity.getSlotForHand(hand));
            }
        }
    }

    private int disableBlockingForTicks(float baseSeconds) {
        float seconds = baseSeconds * this.disableCooldownScale;
        return seconds > 0.0F ? Math.round(seconds * 20.0F) : 0;
    }

    public int blockDelayTicks() {
        return Math.round(this.blockDelaySeconds * 20.0F);
    }

    public float resolveBlockedDamage(DamageSource source, float dealt, double angle) {
        float blocked = 0.0F;
        for (DamageReduction reduction : this.damageReductions) {
            blocked += reduction.resolve(source, dealt, angle);
        }
        return Mth.clamp(blocked, 0.0F, dealt);
    }

    public record DamageReduction(float horizontalBlockingAngle, Optional<HolderSet<DamageType>> type, float base, float factor) {
        public static final Codec<DamageReduction> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("horizontal_blocking_angle", 90.0F).forGetter(DamageReduction::horizontalBlockingAngle),
                RegistryCodecs.homogeneousList(Registries.DAMAGE_TYPE).optionalFieldOf("type").forGetter(DamageReduction::type),
                Codec.FLOAT.fieldOf("base").forGetter(DamageReduction::base),
                Codec.FLOAT.fieldOf("factor").forGetter(DamageReduction::factor))
            .apply(i, DamageReduction::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, DamageReduction> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, DamageReduction::horizontalBlockingAngle,
            ByteBufCodecs.holderSet(Registries.DAMAGE_TYPE).apply(ByteBufCodecs::optional), DamageReduction::type,
            ByteBufCodecs.FLOAT, DamageReduction::base,
            ByteBufCodecs.FLOAT, DamageReduction::factor,
            DamageReduction::new);

        public float resolve(DamageSource source, float dealt, double angle) {
            if (angle > (float) (Math.PI / 180.0) * this.horizontalBlockingAngle) {
                return 0.0F;
            }
            return this.type.isPresent() && !this.type.get().contains(source.typeHolder())
                ? 0.0F
                : Mth.clamp(this.base + this.factor * dealt, 0.0F, dealt);
        }
    }

    public record ItemDamageFunction(float threshold, float base, float factor) {
        public static final Codec<ItemDamageFunction> CODEC = RecordCodecBuilder.create(i -> i.group(
                NativeCodecs.NON_NEGATIVE_FLOAT.fieldOf("threshold").forGetter(ItemDamageFunction::threshold),
                Codec.FLOAT.fieldOf("base").forGetter(ItemDamageFunction::base),
                Codec.FLOAT.fieldOf("factor").forGetter(ItemDamageFunction::factor))
            .apply(i, ItemDamageFunction::new));
        public static final StreamCodec<ByteBuf, ItemDamageFunction> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ItemDamageFunction::threshold,
            ByteBufCodecs.FLOAT, ItemDamageFunction::base,
            ByteBufCodecs.FLOAT, ItemDamageFunction::factor,
            ItemDamageFunction::new);
        public static final ItemDamageFunction DEFAULT = new ItemDamageFunction(1.0F, 0.0F, 1.0F);

        public int apply(float dealt) {
            return dealt < this.threshold ? 0 : Mth.floor(this.base + this.factor * dealt);
        }
    }
}
