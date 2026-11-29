package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.consume.ConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.type.BlocksAttacks;
import com.coolfreeze23.vbparity.systems.component.type.Consumable;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DamageResistant;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DeathProtection;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Enchantable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Repairable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseCooldown;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseRemainder;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Weapon;
import com.coolfreeze23.vbparity.systems.component.type.SulfurCubeContent;
import com.coolfreeze23.vbparity.systems.component.type.TooltipDisplay;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;
import org.jetbrains.annotations.Nullable;

/**
 * The data component types of the current game that 1.21.1 and VanillaBackport lack, registered under {@code minecraft:}
 * with the current game's codecs, so datapacks, commands and saves that name them load. Registration is unconditional
 * (it is additive, and an item saved with one of these components must keep loading even with the switch off); what the
 * components do is gated by {@code native_components} where they are read.
 * <p>
 * Each id is registered only if no other mod registered it first. Then the other mod's type is used and this mod's
 * behaviour for that component stays off (its field is null).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeComponents {
    public static final ResourceKey<Registry<ConsumeEffect.Type<?>>> CONSUME_EFFECT_TYPE_KEY =
        ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("consume_effect_type"));
    public static final Registry<ConsumeEffect.Type<?>> CONSUME_EFFECT_TYPES = new RegistryBuilder<>(CONSUME_EFFECT_TYPE_KEY).sync(true).create();

    private static final Map<String, DataComponentType<?>> PENDING = new LinkedHashMap<>();
    private static final List<String> FOREIGN = new ArrayList<>();
    private static final java.util.Set<DataComponentType<?>> REGISTERED = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    @Nullable public static DataComponentType<TooltipDisplay> TOOLTIP_DISPLAY = add("tooltip_display",
        b -> b.persistent(TooltipDisplay.CODEC).networkSynchronized(TooltipDisplay.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<Consumable> CONSUMABLE = add("consumable",
        b -> b.persistent(Consumable.CODEC).networkSynchronized(Consumable.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<UseRemainder> USE_REMAINDER = add("use_remainder",
        b -> b.persistent(UseRemainder.CODEC).networkSynchronized(UseRemainder.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<UseCooldown> USE_COOLDOWN = add("use_cooldown",
        b -> b.persistent(UseCooldown.CODEC).networkSynchronized(UseCooldown.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<DamageResistant> DAMAGE_RESISTANT = add("damage_resistant",
        b -> b.persistent(DamageResistant.CODEC).networkSynchronized(DamageResistant.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<Weapon> WEAPON = add("weapon",
        b -> b.persistent(Weapon.CODEC).networkSynchronized(Weapon.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<Enchantable> ENCHANTABLE = add("enchantable",
        b -> b.persistent(Enchantable.CODEC).networkSynchronized(Enchantable.STREAM_CODEC.cast()).cacheEncoding());
    @Nullable public static DataComponentType<Equippable> EQUIPPABLE = add("equippable",
        b -> b.persistent(Equippable.CODEC).networkSynchronized(Equippable.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<Repairable> REPAIRABLE = add("repairable",
        b -> b.persistent(Repairable.CODEC).networkSynchronized(Repairable.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<net.minecraft.util.Unit> GLIDER = add("glider",
        b -> b.persistent(net.minecraft.util.Unit.CODEC).networkSynchronized(net.minecraft.network.codec.StreamCodec.unit(net.minecraft.util.Unit.INSTANCE)));
    @Nullable public static DataComponentType<ResourceLocation> TOOLTIP_STYLE = add("tooltip_style",
        b -> b.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<DeathProtection> DEATH_PROTECTION = add("death_protection",
        b -> b.persistent(DeathProtection.CODEC).networkSynchronized(DeathProtection.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<BlocksAttacks> BLOCKS_ATTACKS = add("blocks_attacks",
        b -> b.persistent(BlocksAttacks.CODEC).networkSynchronized(BlocksAttacks.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<Float> POTION_DURATION_SCALE = add("potion_duration_scale",
        b -> b.persistent(NativeCodecs.NON_NEGATIVE_FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).cacheEncoding());
    @Nullable public static DataComponentType<Holder<TrimMaterial>> PROVIDES_TRIM_MATERIAL = add("provides_trim_material",
        b -> b.persistent(TrimMaterial.CODEC).networkSynchronized(TrimMaterial.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.ProvidesBannerPatterns> PROVIDES_BANNER_PATTERNS = add("provides_banner_patterns",
        b -> b.persistent(com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.ProvidesBannerPatterns.CODEC)
            .networkSynchronized(com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.ProvidesBannerPatterns.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<Holder<SoundEvent>> BREAK_SOUND = add("break_sound",
        b -> b.persistent(SoundEvent.CODEC).networkSynchronized(SoundEvent.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<ResourceLocation> ITEM_MODEL = add("item_model",
        b -> b.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).cacheEncoding());
    @Nullable public static DataComponentType<DyeColor> DYE = add("dye",
        b -> b.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));
    @Nullable public static DataComponentType<SulfurCubeContent> SULFUR_CUBE_CONTENT = add("sulfur_cube_content",
        b -> b.persistent(SulfurCubeContent.CODEC).networkSynchronized(SulfurCubeContent.STREAM_CODEC).cacheEncoding());

    static {
        VariantComponents.declare();
    }

    private NativeComponents() {
    }

    /** Declares a component; it is registered in {@link #onRegister} unless the id is already taken. */
    public static <T> DataComponentType<T> add(String id, UnaryOperator<DataComponentType.Builder<T>> builder) {
        DataComponentType<T> type = builder.apply(DataComponentType.builder()).build();
        PENDING.put(id, type);
        return type;
    }

    @SubscribeEvent
    static void onNewRegistry(NewRegistryEvent event) {
        event.register(CONSUME_EFFECT_TYPES);
    }

    // LOW, not LOWEST: player/PotionScale registers minecraft:potion_duration_scale at LOWEST only if it is absent and looks it
    // up by id, so this one must run first; with both at LOWEST the order depended on class-scan order.
    @SubscribeEvent(priority = EventPriority.LOW)
    static void onRegister(RegisterEvent event) {
        event.register(CONSUME_EFFECT_TYPE_KEY, helper -> {
            helper.register(ResourceLocation.withDefaultNamespace("apply_effects"), ConsumeEffect.Type.APPLY_EFFECTS);
            helper.register(ResourceLocation.withDefaultNamespace("remove_effects"), ConsumeEffect.Type.REMOVE_EFFECTS);
            helper.register(ResourceLocation.withDefaultNamespace("clear_all_effects"), ConsumeEffect.Type.CLEAR_ALL_EFFECTS);
            helper.register(ResourceLocation.withDefaultNamespace("teleport_randomly"), ConsumeEffect.Type.TELEPORT_RANDOMLY);
            helper.register(ResourceLocation.withDefaultNamespace("play_sound"), ConsumeEffect.Type.PLAY_SOUND);
        });
        event.register(Registries.ITEM_SUB_PREDICATE_TYPE, helper -> {
            ResourceLocation id = ResourceLocation.withDefaultNamespace("villager/variant");
            if (!BuiltInRegistries.ITEM_SUB_PREDICATE_TYPE.containsKey(id)) {
                helper.register(id, VillagerVariantPredicate.TYPE);
            }
        });
        if (!event.getRegistryKey().equals(Registries.DATA_COMPONENT_TYPE)) {
            return;
        }
        Registry<DataComponentType<?>> registry = BuiltInRegistries.DATA_COMPONENT_TYPE;
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> {
            for (Map.Entry<String, DataComponentType<?>> entry : PENDING.entrySet()) {
                ResourceLocation id = ResourceLocation.withDefaultNamespace(entry.getKey());
                if (registry.containsKey(id)) {
                    FOREIGN.add(entry.getKey());
                    VBParity.LOG.info("Data component {} is already registered by another mod; using it", id);
                    continue;
                }
                helper.register(id, entry.getValue());
                REGISTERED.add(entry.getValue());
            }
        });
        // The add-on's trade cost component answers to its native id too.
        registry.addAlias(ResourceLocation.withDefaultNamespace("additional_trade_cost"),
            ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "additional_trade_cost"));
    }

    /**
     * The registered type for this declared one: the declared type when this mod registered it, else null (the id
     * belongs to another mod, whose value class this mod does not know).
     */
    @Nullable
    public static <T> DataComponentType<T> active(@Nullable DataComponentType<T> declared) {
        if (declared == null) {
            return null;
        }
        return REGISTERED.contains(declared) ? declared : null;
    }

    public static boolean on() {
        try {
            return ParityConfig.NATIVE_COMPONENTS.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** {@code stack.get(type)} when the switch is on and the type is this mod's; else null. */
    @Nullable
    public static <T> T get(ItemStack stack, @Nullable DataComponentType<T> type) {
        DataComponentType<T> t = active(type);
        return t != null && on() ? stack.get(t) : null;
    }

    public static float potionDurationScale(ItemStack stack) {
        Float scale = get(stack, POTION_DURATION_SCALE);
        return scale != null ? scale : 1.0F;
    }

    public static List<String> foreign() {
        return FOREIGN;
    }

    public static Codec<ResourceLocation> idCodec() {
        return ResourceLocation.CODEC;
    }
}
