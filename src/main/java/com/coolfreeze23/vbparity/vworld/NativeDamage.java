package com.coolfreeze23.vbparity.vworld;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;

/**
 * WORLD-16: the native mace_smash and ender_pearl damage types. They are data (damage_type/*.json), so a pack can remove
 * them; then the 1.21.1 source is kept.
 */
public final class NativeDamage {
    public static final ResourceKey<DamageType> MACE_SMASH = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.withDefaultNamespace("mace_smash"));
    public static final ResourceKey<DamageType> ENDER_PEARL = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.withDefaultNamespace("ender_pearl"));

    private NativeDamage() {
    }

    public static boolean on() {
        return WorldSwitches.on(ParityConfig.NATIVE_DAMAGE_TYPES);
    }

    private static Optional<Holder.Reference<DamageType>> type(Entity entity, ResourceKey<DamageType> key) {
        return entity.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolder(key);
    }

    /**
     * Native ItemStack.getDamageSource: a mace that can smash (MaceItem.getItemDamageSource) gives mace_smash. Only the
     * plain player/mob attack source is replaced, so a weapon's own damage type (spears) still wins, as natively. If a
     * datapack removes the type, the 1.21.1 source stays.
     */
    public static DamageSource attackSource(LivingEntity attacker, ItemStack weapon, DamageSource original) {
        // The one mace_smash hook (players and mobs): native_damage_types AND its alias native_mace_smash_damage_type.
        if (!ParityConfig.nativeMaceSmashDamage()
            || !(weapon.getItem() instanceof MaceItem) || !MaceItem.canSmashAttack(attacker)
            || !(original.is(DamageTypes.PLAYER_ATTACK) || original.is(DamageTypes.MOB_ATTACK))) {
            return original;
        }
        return type(attacker, MACE_SMASH).map(h -> new DamageSource(h, attacker)).orElse(original);
    }

    /** Native ThrownEnderpearl: the landing damage is damageSources().enderPearl(). */
    public static DamageSource pearlSource(Entity entity, DamageSource original) {
        if (!on()) {
            return original;
        }
        return type(entity, ENDER_PEARL).map(h -> new DamageSource(h)).orElse(original);
    }

    /** Native ServerPlayer.isInvulnerableTo: changing dimension does not protect from ender pearl damage. */
    public static boolean isEnderPearl(DamageSource source) {
        return on() && source.is(ENDER_PEARL);
    }

    static boolean isPlayerAttack(DamageSource source) {
        return source.is(DamageTypeTags.IS_PLAYER_ATTACK);
    }
}
