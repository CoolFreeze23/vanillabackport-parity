package com.coolfreeze23.vbparity.undead;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.ZombieNautilus;
import com.coolfreeze23.vbparity.ai.AiParity;
import com.coolfreeze23.vbparity.mayhem.ImpulseContext;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 rules for the zombie, skeleton and piglin families, daylight burning, mob item pickup and the mace smash.
 * Every rule that changes vanilla behaviour reads its {@link ParityConfig} switch at use time.
 */
public final class UndeadParity {
    public static final TagKey<EntityType<?>> BURN_IN_DAYLIGHT = TagKey.create(Registries.ENTITY_TYPE, mc("burn_in_daylight"));
    public static final TagKey<Item> SKELETON_PREFERRED_WEAPONS = itemTag("skeleton_preferred_weapons");
    public static final TagKey<Item> DROWNED_PREFERRED_WEAPONS = itemTag("drowned_preferred_weapons");
    public static final TagKey<Item> PIGLIN_PREFERRED_WEAPONS = itemTag("piglin_preferred_weapons");
    public static final TagKey<Item> PILLAGER_PREFERRED_WEAPONS = itemTag("pillager_preferred_weapons");
    public static final TagKey<Item> WITHER_SKELETON_DISLIKED_WEAPONS = itemTag("wither_skeleton_disliked_weapons");
    public static final TagKey<Item> PIGLIN_SAFE_ARMOR = itemTag("piglin_safe_armor");
    public static final TagKey<Block> STRAY_IMMUNE_TO = blockTag("stray_immune_to");
    public static final TagKey<Block> WITHER_IMMUNE_TO = blockTag("wither_immune_to");
    public static final TagKey<Block> WITHER_SKELETON_IMMUNE_TO = blockTag("wither_skeleton_immune_to");
    /** The mace_smash damage type; the smash source itself is NativeDamage.attackSource (one hook for players and mobs). */
    public static final ResourceKey<DamageType> MACE_SMASH = com.coolfreeze23.vbparity.vworld.NativeDamage.MACE_SMASH;

    /** Native Timelines (day): MONSTERS_BURN keyframes, a boolean step track over the 24000-tick day. */
    public static final long BURN_STOPS = 12542L;
    public static final long BURN_STARTS = 23460L;

    private UndeadParity() {
    }

    private static ResourceLocation mc(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, mc(path));
    }

    private static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, mc(path));
    }

    public static boolean on(ModConfigSpec.BooleanValue value) {
        return ParityConfig.on(value);
    }

    /** Vanilla and VanillaBackport entity types (both register in the minecraft namespace); other mods keep their own rules. */
    public static boolean isVanillaType(Entity entity) {
        return "minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace());
    }

    // ------------------------------------------------------------------ HOS-Z03 / Z10 / Z13 / C06 daylight burning

    /** Native MONSTERS_BURN: true from 23460 to 12542 (wrapping) in a dimension with a day cycle, whatever the weather. */
    public static boolean monstersBurn(Level level) {
        return !level.dimensionType().hasFixedTime() && burnsAt(level.getDayTime());
    }

    public static boolean burnsAt(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= BURN_STARTS || t < BURN_STOPS;
    }

    /** Mobs whose 1.21.1 class burns them itself (zombies, skeletons, phantoms, VB's zombie nautilus). */
    public static boolean legacyBurner(Mob mob) {
        return mob instanceof Zombie || mob instanceof AbstractSkeleton || mob instanceof Phantom || mob instanceof ZombieNautilus;
    }

    /** The class's own 1.21.1 burn is switched off: native burns only through Mob.aiStep and the tag. */
    public static boolean legacyBurnOff(Mob mob) {
        return on(ParityConfig.NATIVE_SUN_BURN) && isVanillaType(mob);
    }

    /**
     * Native Mob.aiStep: {@code if (this.is(BURN_IN_DAYLIGHT)) burnUndead();}. The zombie horse keeps its own native burn
     * (AI-MNT-06, same place and body). A modded subclass of a 1.21.1 burner keeps its own burn and is not burnt twice.
     */
    public static boolean burnsByTag(Mob mob) {
        return on(ParityConfig.NATIVE_SUN_BURN)
            && mob.getType().is(BURN_IN_DAYLIGHT)
            && !(mob instanceof ZombieHorse)
            && (!legacyBurner(mob) || isVanillaType(mob));
    }

    /** Native sunProtectionSlot: BODY for the zombie horse and zombie nautilus, HEAD otherwise. */
    public static EquipmentSlot sunProtectionSlot(Mob mob) {
        return mob instanceof ZombieNautilus || mob instanceof ZombieHorse ? EquipmentSlot.BODY : EquipmentSlot.HEAD;
    }

    // ------------------------------------------------------------------ HOS-Z04 / P14 mob item pickup

    /** Native getPreferredWeaponType. */
    @Nullable
    public static TagKey<Item> preferredWeaponType(Mob mob) {
        if (mob instanceof Piglin) {
            return mob.isBaby() ? null : PIGLIN_PREFERRED_WEAPONS;
        } else if (mob instanceof WitherSkeleton) {
            return null;
        } else if (mob instanceof AbstractSkeleton) {
            return SKELETON_PREFERRED_WEAPONS;
        } else if (mob instanceof Pillager) {
            return PILLAGER_PREFERRED_WEAPONS;
        } else if (mob instanceof Drowned) {
            return DROWNED_PREFERRED_WEAPONS;
        }
        return null;
    }

    /**
     * The one native canReplaceCurrentItem gate (Mob and Piglin): every swap while native_mob_item_pickup is on, and
     * always for swaps that involve a VanillaBackport spear (AI-SPR-D1/D2: VB content, VB's has_spears).
     */
    public static boolean nativeItemPickup(ItemStack candidate, ItemStack existing) {
        return on(ParityConfig.NATIVE_MOB_ITEM_PICKUP)
            || AiParity.spearsOn() && (AiParity.isSpear(candidate) || AiParity.isSpear(existing));
    }

    /** Native Mob.canReplaceCurrentItem(new, current, slot), slot = the slot the new item goes to. */
    public static boolean canReplaceCurrentItem(Mob mob, ItemStack candidate, ItemStack existing) {
        if (existing.isEmpty()) {
            return true;
        }
        EquipmentSlot slot = mob.getEquipmentSlotForItem(candidate);
        if (slot.isArmor()) {
            return compareArmor(mob, candidate, existing, slot);
        }
        return slot == EquipmentSlot.MAINHAND && compareWeapons(mob, candidate, existing, slot);
    }

    private static boolean compareArmor(Mob mob, ItemStack candidate, ItemStack existing, EquipmentSlot slot) {
        if (EnchantmentHelper.has(existing, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
            return false;
        }
        double newDefense = attributeWith(mob, candidate, Attributes.ARMOR, slot);
        double oldDefense = attributeWith(mob, existing, Attributes.ARMOR, slot);
        double newToughness = attributeWith(mob, candidate, Attributes.ARMOR_TOUGHNESS, slot);
        double oldToughness = attributeWith(mob, existing, Attributes.ARMOR_TOUGHNESS, slot);
        if (newDefense != oldDefense) {
            return newDefense > oldDefense;
        }
        return newToughness != oldToughness ? newToughness > oldToughness : AiParity.canReplaceEqualItem(candidate, existing);
    }

    private static boolean compareWeapons(Mob mob, ItemStack candidate, ItemStack existing, EquipmentSlot slot) {
        TagKey<Item> preferred = preferredWeaponType(mob);
        if (preferred != null) {
            if (existing.is(preferred) && !candidate.is(preferred)) {
                return false;
            }
            if (!existing.is(preferred) && candidate.is(preferred)) {
                return true;
            }
        }
        double newDamage = attributeWith(mob, candidate, Attributes.ATTACK_DAMAGE, slot);
        double oldDamage = attributeWith(mob, existing, Attributes.ATTACK_DAMAGE, slot);
        return newDamage != oldDamage ? newDamage > oldDamage : AiParity.canReplaceEqualItem(candidate, existing);
    }

    /**
     * Native getApproximateAttributeWith: the mob's base value plus the stack's modifiers for that slot, in list order.
     * 1.21.1 armour keeps its modifiers as the item default rather than a component; NeoForge's getAttributeModifiers
     * returns the component, or that default when the component is empty.
     */
    public static double attributeWith(Mob mob, ItemStack stack, Holder<Attribute> attribute, EquipmentSlot slot) {
        double base = mob.getAttributes().hasAttribute(attribute) ? mob.getAttributeBaseValue(attribute) : 0.0;
        ItemAttributeModifiers modifiers = stack.isEmpty() ? ItemAttributeModifiers.EMPTY : stack.getAttributeModifiers();
        double value = base;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (!entry.slot().test(slot) || entry.attribute().value() != attribute.value()) {
                continue;
            }
            double amount = entry.modifier().amount();
            AttributeModifier.Operation op = entry.modifier().operation();
            value += switch (op) {
                case ADD_VALUE -> amount;
                case ADD_MULTIPLIED_BASE -> amount * base;
                case ADD_MULTIPLIED_TOTAL -> amount * value;
            };
        }
        return value;
    }

    /** Native Piglin.canReplaceCurrentItem. */
    public static boolean piglinCanReplaceCurrentItem(Piglin piglin, ItemStack candidate, ItemStack existing) {
        if (EnchantmentHelper.has(existing, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
            return false;
        }
        TagKey<Item> preferred = preferredWeaponType(piglin);
        boolean newWanted = candidate.is(ItemTags.PIGLIN_LOVED) || preferred != null && candidate.is(preferred);
        boolean curWanted = existing.is(ItemTags.PIGLIN_LOVED) || preferred != null && existing.is(preferred);
        if (newWanted && !curWanted) {
            return true;
        }
        if (!newWanted && curWanted) {
            return false;
        }
        return canReplaceCurrentItem(piglin, candidate, existing);
    }

    /**
     * Native PiglinAi.isWearingSafeArmor: any armour slot holds #piglin_safe_armor. Items of other mods also count when
     * NeoForge's makesPiglinsNeutral says so (their own golden armour).
     */
    public static boolean isWearingSafeArmor(LivingEntity entity) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) {
                continue;
            }
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.is(PIGLIN_SAFE_ARMOR)) {
                return true;
            }
            if (!stack.isEmpty() && !"minecraft".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())
                && stack.makesPiglinsNeutral(entity)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ HOS-P01 brain sensors

    /** Vanilla brain mobs whose native sensors use FOLLOW_RANGE and draw their start delay from the mob's random. */
    public static boolean nativeBrainRange(@Nullable Entity entity) {
        return (entity instanceof AbstractPiglin || entity instanceof Hoglin || entity instanceof Zoglin
            || entity instanceof Warden || entity instanceof Breeze)
            && on(ParityConfig.NATIVE_BRAIN_FOLLOW_RANGE);
    }

    // ------------------------------------------------------------------ HOS-M01..M04 mace

    /** Native MaceItem.hurtEnemy for a mob attacker (1.21.1 runs it for server players only). */
    public static void mobSmash(Mob attacker, LivingEntity target) {
        if (!MaceItem.canSmashAttack(attacker) || !(attacker.level() instanceof ServerLevel level)) {
            return;
        }
        attacker.setDeltaMovement(attacker.getDeltaMovement().with(net.minecraft.core.Direction.Axis.Y, 0.01F));
        ImpulseContext context = (ImpulseContext) attacker;
        Vec3 old = context.vbparity$impulseImpactPos();
        Vec3 impact = old != null && old.y <= attacker.position().y ? old : attacker.position();
        context.vbparity$setIgnoreFallDamageFromCurrentImpulse(impact);
        if (target.onGround()) {
            SoundEvent sound = attacker.fallDistance > 5.0 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND;
            level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), sound, attacker.getSoundSource(), 1.0F, 1.0F);
        } else {
            level.playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.MACE_SMASH_AIR, attacker.getSoundSource(), 1.0F, 1.0F);
        }
        smashKnockback(level, attacker, target);
    }

    /** Native MaceItem.knockback. */
    private static void smashKnockback(Level level, Entity attacker, Entity entity) {
        level.levelEvent(2013, entity.getOnPos(), 750);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, entity.getBoundingBox().inflate(3.5), nativeKnockbackPredicate(attacker, entity));
        for (LivingEntity other : nearby) {
            Vec3 direction = other.position().subtract(entity.position());
            double power = (3.5 - direction.length()) * 0.7F * (attacker.fallDistance > 5.0 ? 2 : 1)
                * (1.0 - other.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            Vec3 push = direction.normalize().scale(power);
            if (power > 0.0) {
                other.push(push.x, 0.7F, push.z);
                if (other instanceof ServerPlayer player) {
                    player.connection.send(new ClientboundSetEntityMotionPacket(player));
                }
            }
        }
    }

    /** Native Entity.isAlliedTo(Entity): symmetric (either side's team, or a pet's owner chain). */
    public static boolean alliedEitherWay(Entity a, Entity b) {
        return a == b || a.isAlliedTo(b) || b.isAlliedTo(a);
    }

    /** Native MaceItem.knockbackPredicate(attacker, hit entity). */
    public static Predicate<LivingEntity> nativeKnockbackPredicate(Entity attacker, Entity entity) {
        return nearby -> {
            boolean notSpectator = !nearby.isSpectator();
            boolean notPlayer = nearby != attacker && nearby != entity;
            boolean notAllied = !alliedEitherWay(attacker, nearby);
            boolean notTamedByTarget = !(nearby instanceof TamableAnimal animal && entity instanceof LivingEntity owner
                && animal.isTame() && animal.isOwnedBy(owner));
            boolean notArmorStand = !(nearby instanceof ArmorStand stand && stand.isMarker());
            boolean withinRange = entity.distanceToSqr(nearby) <= Math.pow(3.5, 2.0);
            boolean notFlyingInCreative = !(nearby instanceof Player player && player.isCreative() && player.getAbilities().flying);
            return notSpectator && notPlayer && notAllied && notTamedByTarget && notArmorStand && withinRange && notFlyingInCreative;
        };
    }

    /** HOS-M04: the extra exclusions native adds to 1.21.1's player knockback predicate. */
    public static Predicate<LivingEntity> nativeKnockbackExtras(Player player, Entity entity) {
        return nearby -> !alliedEitherWay(player, nearby)
            && !(nearby instanceof TamableAnimal animal && entity instanceof LivingEntity owner && animal.isTame() && animal.isOwnedBy(owner))
            && !(nearby instanceof Player other && other.isCreative() && other.getAbilities().flying);
    }
}
