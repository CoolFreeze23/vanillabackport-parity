package com.coolfreeze23.vbparity.systems.core;

import com.blackgear.vanillabackport.common.registries.entities.ModEntityTypes;
import com.coolfreeze23.vbparity.VBParity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-18: the current game's attribute ids (no {@code generic.}/{@code player.}/{@code zombie.} prefix) are registry
 * aliases of the 1.21.1 ids, so commands, item modifiers, loot functions and predicates using them resolve; saves keep the
 * old ids. SYS-19: the current game's {@code tempt_range}, {@code camera_distance}, {@code name_tag_distance} and
 * {@code below_name_distance} attributes (registered only if no other mod has them), on every living entity like native
 * {@code createLivingAttributes} (plus {@code entity_interaction_range}), {@code tempt_range} on the native animals, and the
 * native per-type values.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeAttributes {
    public static final ResourceLocation TEMPT_RANGE_ID = ResourceLocation.withDefaultNamespace("tempt_range");
    public static final ResourceLocation CAMERA_DISTANCE_ID = ResourceLocation.withDefaultNamespace("camera_distance");
    public static final ResourceLocation NAME_TAG_DISTANCE_ID = ResourceLocation.withDefaultNamespace("name_tag_distance");
    public static final ResourceLocation BELOW_NAME_DISTANCE_ID = ResourceLocation.withDefaultNamespace("below_name_distance");

    /** The 1.21.1 ids that the current game renamed by dropping their prefix. */
    public static final List<String> PREFIXED = List.of(
        "generic.armor", "generic.armor_toughness", "generic.attack_damage", "generic.attack_knockback", "generic.attack_speed",
        "generic.burning_time", "generic.explosion_knockback_resistance", "generic.fall_damage_multiplier", "generic.flying_speed",
        "generic.follow_range", "generic.gravity", "generic.jump_strength", "generic.knockback_resistance", "generic.luck",
        "generic.max_absorption", "generic.max_health", "generic.movement_efficiency", "generic.movement_speed",
        "generic.oxygen_bonus", "generic.safe_fall_distance", "generic.scale", "generic.step_height",
        "generic.water_movement_efficiency", "player.block_break_speed", "player.block_interaction_range",
        "player.entity_interaction_range", "player.mining_efficiency", "player.sneaking_speed", "player.submerged_mining_speed",
        "player.sweeping_damage_ratio", "zombie.spawn_reinforcements");

    /** Entity types whose native attributes come from {@code Animal.createAnimalAttributes} (tempt range 10). */
    private static final Set<String> NATIVE_ANIMALS = Set.of(
        "armadillo", "axolotl", "bee", "camel", "camel_husk", "cat", "chicken", "cow", "donkey", "fox", "frog", "goat", "horse",
        "llama", "mooshroom", "mule", "nautilus", "ocelot", "panda", "parrot", "pig", "polar_bear", "rabbit", "sheep",
        "skeleton_horse", "sniffer", "strider", "tadpole", "trader_llama", "turtle", "wolf", "zombie_horse", "zombie_nautilus");

    private NativeAttributes() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ATTRIBUTE)) {
            return;
        }
        Registry<Attribute> registry = event.getRegistry(Registries.ATTRIBUTE);
        for (String old : PREFIXED) {
            ResourceLocation from = ResourceLocation.withDefaultNamespace(old.substring(old.indexOf('.') + 1));
            if (!registry.containsKey(from)) {
                registry.addAlias(from, ResourceLocation.withDefaultNamespace(old));
            }
        }
        event.register(Registries.ATTRIBUTE, helper -> {
            registerIfAbsent(registry, helper, TEMPT_RANGE_ID, new RangedAttribute("attribute.name.tempt_range", 10.0, 0.0, 2048.0));
            registerIfAbsent(registry, helper, CAMERA_DISTANCE_ID, new RangedAttribute("attribute.name.camera_distance", 4.0, 0.0, 32.0).setSyncable(true));
            registerIfAbsent(registry, helper, NAME_TAG_DISTANCE_ID, new RangedAttribute("attribute.name.name_tag_distance", 64.0, 0.0, 512.0).setSyncable(true));
            registerIfAbsent(registry, helper, BELOW_NAME_DISTANCE_ID, new RangedAttribute("attribute.name.below_name_distance", 10.0, 0.0, 512.0).setSyncable(true));
        });
    }

    private static void registerIfAbsent(Registry<Attribute> registry, RegisterEvent.RegisterHelper<Attribute> helper, ResourceLocation id, Attribute attribute) {
        if (registry.containsKey(id)) {
            VBParity.LOG.info("Attribute {} already registered by another mod; using it", id);
            return;
        }
        helper.register(id, attribute);
    }

    @Nullable
    public static Holder<Attribute> holder(ResourceLocation id) {
        Optional<Holder.Reference<Attribute>> holder = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceKey.create(Registries.ATTRIBUTE, id));
        return holder.orElse(null);
    }

    @Nullable
    public static Holder<Attribute> temptRange() {
        return holder(TEMPT_RANGE_ID);
    }

    @Nullable
    public static Holder<Attribute> cameraDistance() {
        return holder(CAMERA_DISTANCE_ID);
    }

    @Nullable
    public static Holder<Attribute> nameTagDistance() {
        return holder(NAME_TAG_DISTANCE_ID);
    }

    @Nullable
    public static Holder<Attribute> belowNameDistance() {
        return holder(BELOW_NAME_DISTANCE_ID);
    }

    @SubscribeEvent
    public static void onModifyAttributes(EntityAttributeModificationEvent event) {
        Holder<Attribute> tempt = temptRange();
        Holder<Attribute> camera = cameraDistance();
        Holder<Attribute> nameTag = nameTagDistance();
        Holder<Attribute> belowName = belowNameDistance();
        for (EntityType<? extends LivingEntity> type : event.getTypes()) {
            addIfMissing(event, type, Attributes.ENTITY_INTERACTION_RANGE, null);
            addIfMissing(event, type, camera, null);
            addIfMissing(event, type, nameTag, null);
            addIfMissing(event, type, belowName, null);
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if ("minecraft".equals(id.getNamespace()) && NATIVE_ANIMALS.contains(id.getPath())) {
                addIfMissing(event, type, tempt, 10.0);
            }
        }
        set(event, EntityType.ENDER_DRAGON, camera, 16.0);
        set(event, EntityType.GHAST, camera, 8.0);
        set(event, EntityType.GIANT, camera, 16.0);
        set(event, ModEntityTypes.HAPPY_GHAST.get(), tempt, 16.0);
        set(event, ModEntityTypes.HAPPY_GHAST.get(), camera, 8.0);
        set(event, ModEntityTypes.SULFUR_CUBE.get(), tempt, 8.0);
    }

    private static void addIfMissing(EntityAttributeModificationEvent event, EntityType<? extends LivingEntity> type, @Nullable Holder<Attribute> attribute,
                                     @Nullable Double value) {
        if (attribute == null || event.has(type, attribute)) {
            return;
        }
        if (value == null) {
            event.add(type, attribute);
        } else {
            event.add(type, attribute, value);
        }
    }

    private static void set(EntityAttributeModificationEvent event, EntityType<? extends LivingEntity> type, @Nullable Holder<Attribute> attribute, double value) {
        if (attribute != null && event.getTypes().contains(type)) {
            event.add(type, attribute, value);
        }
    }
}
