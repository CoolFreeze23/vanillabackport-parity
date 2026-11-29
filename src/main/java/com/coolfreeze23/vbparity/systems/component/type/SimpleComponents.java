package com.coolfreeze23.vbparity.systems.component.type;

import com.coolfreeze23.vbparity.systems.component.NativeCodecs;
import com.coolfreeze23.vbparity.systems.component.consume.ApplyStatusEffectsConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.ClearAllStatusEffectsConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.ConsumeEffect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The small native 26.2 component records. */
public final class SimpleComponents {
    private SimpleComponents() {
    }

    /** {@code minecraft:use_remainder}. */
    public record UseRemainder(ItemStack convertInto) {
        public static final Codec<UseRemainder> CODEC = ItemStack.CODEC.xmap(UseRemainder::new, UseRemainder::convertInto);
        public static final StreamCodec<RegistryFriendlyByteBuf, UseRemainder> STREAM_CODEC =
            ItemStack.STREAM_CODEC.map(UseRemainder::new, UseRemainder::convertInto);

        public ItemStack convertIntoRemainder(ItemStack used, int countBefore, boolean infinite, java.util.function.Consumer<ItemStack> onExtra) {
            if (infinite || used.getCount() >= countBefore) {
                return used;
            }
            ItemStack remainder = this.convertInto.copy();
            if (used.isEmpty()) {
                return remainder;
            }
            onExtra.accept(remainder);
            return used;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof UseRemainder other && ItemStack.matches(this.convertInto, other.convertInto);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(this.convertInto) * 31 + this.convertInto.getCount();
        }
    }

    /** {@code minecraft:use_cooldown}. */
    public record UseCooldown(float seconds, Optional<ResourceLocation> cooldownGroup) {
        public static final Codec<UseCooldown> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(UseCooldown::seconds),
                ResourceLocation.CODEC.optionalFieldOf("cooldown_group").forGetter(UseCooldown::cooldownGroup))
            .apply(i, UseCooldown::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, UseCooldown> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, UseCooldown::seconds,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional), UseCooldown::cooldownGroup,
            UseCooldown::new);

        public int ticks() {
            return (int) (this.seconds * 20.0F);
        }

        public void apply(ItemStack stack, LivingEntity user) {
            if (user instanceof Player player) {
                CooldownGroups.addCooldown(player, stack, this.ticks());
            }
        }
    }

    /** {@code minecraft:damage_resistant}. */
    public record DamageResistant(HolderSet<DamageType> types) {
        public static final Codec<DamageResistant> CODEC = RecordCodecBuilder.create(i -> i.group(
                RegistryCodecs.homogeneousList(Registries.DAMAGE_TYPE).fieldOf("types").forGetter(DamageResistant::types))
            .apply(i, DamageResistant::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, DamageResistant> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderSet(Registries.DAMAGE_TYPE), DamageResistant::types, DamageResistant::new);

        public boolean isResistantTo(DamageSource source) {
            return this.types.contains(source.typeHolder());
        }
    }

    /** {@code minecraft:weapon}. */
    public record Weapon(int itemDamagePerAttack, float disableBlockingForSeconds) {
        public static final Codec<Weapon> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("item_damage_per_attack", 1).forGetter(Weapon::itemDamagePerAttack),
                NativeCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("disable_blocking_for_seconds", 0.0F).forGetter(Weapon::disableBlockingForSeconds))
            .apply(i, Weapon::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Weapon> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Weapon::itemDamagePerAttack, ByteBufCodecs.FLOAT, Weapon::disableBlockingForSeconds, Weapon::new);
    }

    /** {@code minecraft:enchantable}. */
    public record Enchantable(int value) {
        public static final Codec<Enchantable> CODEC = RecordCodecBuilder.create(
            i -> i.group(ExtraCodecs.POSITIVE_INT.fieldOf("value").forGetter(Enchantable::value)).apply(i, Enchantable::new));
        public static final StreamCodec<ByteBuf, Enchantable> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Enchantable::value, Enchantable::new);

        public Enchantable {
            if (value <= 0) {
                throw new IllegalArgumentException("Enchantment value must be positive, but was " + value);
            }
        }
    }

    /** {@code minecraft:repairable}. */
    public record Repairable(HolderSet<Item> items) {
        public static final Codec<Repairable> CODEC = RecordCodecBuilder.create(i -> i.group(
                RegistryCodecs.homogeneousList(Registries.ITEM).fieldOf("items").forGetter(Repairable::items))
            .apply(i, Repairable::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Repairable> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderSet(Registries.ITEM), Repairable::items, Repairable::new);

        public boolean isValidRepairItem(ItemStack repairItem) {
            return repairItem.is(this.items);
        }
    }

    /** {@code minecraft:death_protection}. */
    public record DeathProtection(List<ConsumeEffect> deathEffects) {
        public static final Codec<DeathProtection> CODEC = RecordCodecBuilder.create(i -> i.group(
                ConsumeEffect.CODEC.listOf().optionalFieldOf("death_effects", List.of()).forGetter(DeathProtection::deathEffects))
            .apply(i, DeathProtection::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, DeathProtection> STREAM_CODEC = StreamCodec.composite(
            ConsumeEffect.STREAM_CODEC.apply(ByteBufCodecs.list()), DeathProtection::deathEffects, DeathProtection::new);

        /** The totem of undying's native value. */
        public static DeathProtection totemOfUndying() {
            return new DeathProtection(List.of(
                ClearAllStatusEffectsConsumeEffect.INSTANCE,
                new ApplyStatusEffectsConsumeEffect(List.of(
                    new MobEffectInstance(MobEffects.REGENERATION, 900, 1),
                    new MobEffectInstance(MobEffects.ABSORPTION, 100, 1),
                    new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0)))));
        }

        public void applyEffects(ItemStack stack, LivingEntity entity) {
            for (ConsumeEffect effect : this.deathEffects) {
                effect.apply(entity.level(), stack, entity);
            }
        }
    }

    /**
     * {@code minecraft:provides_banner_patterns}. Natively the value is the holder set itself; NeoForge requires component
     * values to define equals, so it is wrapped (same codec and stream format).
     */
    public record ProvidesBannerPatterns(HolderSet<net.minecraft.world.level.block.entity.BannerPattern> patterns) {
        public static final Codec<ProvidesBannerPatterns> CODEC = RegistryCodecs.homogeneousList(Registries.BANNER_PATTERN)
            .xmap(ProvidesBannerPatterns::new, ProvidesBannerPatterns::patterns);
        public static final StreamCodec<RegistryFriendlyByteBuf, ProvidesBannerPatterns> STREAM_CODEC =
            ByteBufCodecs.holderSet(Registries.BANNER_PATTERN).map(ProvidesBannerPatterns::new, ProvidesBannerPatterns::patterns);
    }
}
