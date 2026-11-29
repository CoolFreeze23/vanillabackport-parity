package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.systems.component.consume.ApplyStatusEffectsConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.ClearAllStatusEffectsConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.ConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.PlaySoundConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.RemoveStatusEffectsConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.consume.TeleportRandomlyConsumeEffect;
import com.coolfreeze23.vbparity.systems.component.type.BlocksAttacks;
import com.coolfreeze23.vbparity.systems.component.type.Consumable;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import com.coolfreeze23.vbparity.systems.component.type.NativeUseAnimation;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DamageResistant;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DeathProtection;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Enchantable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Repairable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseCooldown;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseRemainder;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Weapon;
import com.coolfreeze23.vbparity.systems.component.type.TooltipDisplay;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * The current game's default components on vanilla items (Items / Item.Properties / Consumables /
 * DataComponents.COMMON_ITEM_COMPONENTS), so component checks such as {@code bread[consumable]}, item predicates and
 * component reads see what native items carry. The 1.21.1 item classes then defer to these components (NativeUse,
 * NativeEquip, NativeBlocking, LivingEntityComponentsMixin), so nothing happens twice; with the switch off the hooks stand
 * aside and the 1.21.1 classes run as before. Defaults are never saved with a stack.
 * <p>
 * Applied to items in the {@code minecraft} namespace (vanilla and VanillaBackport's backported items). Left out because
 * 1.21.1 cannot build them at registration: {@code provides_trim_material} and {@code provides_banner_patterns} refer to
 * datapack registries that do not exist yet (natively they are delayed components).
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeDefaults {
    private NativeDefaults() {
    }

    /** 1.21.1 food values of items whose default food is now the native one (nutrition, saturation, can_always_eat). */
    private static final Map<Item, FoodProperties> LEGACY_FOOD = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<Item, FoodProperties> NATIVE_FOOD = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The food the 1.21.1 eating code should use: an unmodified native default food is answered with the item's 1.21.1
     * values (eat time, effects, container), which the current game keeps in consumable / use_remainder; any other food
     * (a datapack or command value) is used as it is.
     */
    public static FoodProperties legacyFood(ItemStack stack, FoodProperties food) {
        FoodProperties nativeFood = NATIVE_FOOD.get(stack.getItem());
        if (nativeFood != null && nativeFood.equals(food)) {
            FoodProperties legacy = LEGACY_FOOD.get(stack.getItem());
            return legacy != null ? legacy : food;
        }
        return food;
    }

    // --- Consumables (native Consumables) ---
    private static Consumable food(float seconds, List<ConsumeEffect> effects) {
        return new Consumable(seconds, NativeUseAnimation.EAT, NativeCodecs.holder(SoundEvents.GENERIC_EAT), true, effects);
    }

    private static Consumable drink(float seconds, Holder<SoundEvent> sound, List<ConsumeEffect> effects) {
        return new Consumable(seconds, NativeUseAnimation.DRINK, sound, false, effects);
    }

    private static ConsumeEffect effects(float probability, MobEffectInstance... effects) {
        return new ApplyStatusEffectsConsumeEffect(List.of(effects), probability);
    }

    static Map<Item, Consumable> consumables() {
        Map<Item, Consumable> map = new HashMap<>();
        Holder<SoundEvent> drinkSound = NativeCodecs.holder(SoundEvents.GENERIC_DRINK);
        map.put(Items.POTION, drink(1.6F, drinkSound, List.of()));
        map.put(Items.MILK_BUCKET, drink(1.6F, drinkSound, List.of(ClearAllStatusEffectsConsumeEffect.INSTANCE)));
        map.put(Items.HONEY_BOTTLE, drink(2.0F, NativeCodecs.holder(SoundEvents.HONEY_DRINK),
            List.of(new RemoveStatusEffectsConsumeEffect(MobEffects.POISON))));
        map.put(Items.OMINOUS_BOTTLE, drink(1.6F, drinkSound,
            List.of(new PlaySoundConsumeEffect(NativeCodecs.holder(SoundEvents.OMINOUS_BOTTLE_DISPOSE)))));
        map.put(Items.DRIED_KELP, food(0.8F, List.of()));
        map.put(Items.CHICKEN, food(1.6F, List.of(effects(0.3F, new MobEffectInstance(MobEffects.HUNGER, 600, 0)))));
        map.put(Items.ENCHANTED_GOLDEN_APPLE, food(1.6F, List.of(effects(1.0F,
            new MobEffectInstance(MobEffects.REGENERATION, 400, 1), new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 0),
            new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0), new MobEffectInstance(MobEffects.ABSORPTION, 2400, 3)))));
        map.put(Items.GOLDEN_APPLE, food(1.6F, List.of(effects(1.0F,
            new MobEffectInstance(MobEffects.REGENERATION, 100, 1), new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0)))));
        map.put(Items.POISONOUS_POTATO, food(1.6F, List.of(effects(0.6F, new MobEffectInstance(MobEffects.POISON, 100, 0)))));
        map.put(Items.PUFFERFISH, food(1.6F, List.of(effects(1.0F, new MobEffectInstance(MobEffects.POISON, 1200, 1),
            new MobEffectInstance(MobEffects.HUNGER, 300, 2), new MobEffectInstance(MobEffects.CONFUSION, 300, 0)))));
        map.put(Items.ROTTEN_FLESH, food(1.6F, List.of(effects(0.8F, new MobEffectInstance(MobEffects.HUNGER, 600, 0)))));
        map.put(Items.SPIDER_EYE, food(1.6F, List.of(effects(1.0F, new MobEffectInstance(MobEffects.POISON, 100, 0)))));
        map.put(Items.CHORUS_FRUIT, food(1.6F, List.of(new TeleportRandomlyConsumeEffect())));
        return map;
    }

    // --- Equipment assets: 1.21.1 armor material id -> native equipment asset id ---
    private static ResourceLocation asset(Holder<ArmorMaterial> material) {
        String path = material.unwrapKey().map(k -> k.location().getPath()).orElse("iron");
        return ResourceLocation.withDefaultNamespace(switch (path) {
            case "turtle" -> "turtle_scute";
            case "armadillo" -> "armadillo_scute";
            default -> path;
        });
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace(path));
    }

    private static Repairable repairTag(String path) {
        return new Repairable(BuiltInRegistries.ITEM.getOrCreateTag(itemTag(path)));
    }

    private static Repairable repairItem(Item item) {
        return new Repairable(HolderSet.direct(item.builtInRegistryHolder()));
    }

    /** Native ToolMaterial.repairItems for the 1.21.1 tier (by its repair ingredient). */
    private static Repairable tierRepair(TieredItem item) {
        // Vanilla tiers by identity: their repair ingredient may be a tag (player package), and tags are not bound yet here.
        if (item.getTier() instanceof net.minecraft.world.item.Tiers tier) {
            String path = switch (tier.name()) {
                case "WOOD" -> "wooden_tool_materials";
                case "STONE" -> "stone_tool_materials";
                case "IRON" -> "iron_tool_materials";
                case "GOLD" -> "gold_tool_materials";
                case "DIAMOND" -> "diamond_tool_materials";
                case "NETHERITE" -> "netherite_tool_materials";
                default -> null;
            };
            if (path != null) {
                return repairTag(path);
            }
        }
        var ingredient = item.getTier().getRepairIngredient();
        if (ingredient.test(new ItemStack(Items.OAK_PLANKS))) {
            return repairTag("wooden_tool_materials");
        }
        if (ingredient.test(new ItemStack(Items.COBBLESTONE))) {
            return repairTag("stone_tool_materials");
        }
        if (ingredient.test(new ItemStack(Items.COPPER_INGOT))) {
            return repairTag("copper_tool_materials");
        }
        if (ingredient.test(new ItemStack(Items.IRON_INGOT))) {
            return repairTag("iron_tool_materials");
        }
        if (ingredient.test(new ItemStack(Items.GOLD_INGOT))) {
            return repairTag("gold_tool_materials");
        }
        if (ingredient.test(new ItemStack(Items.DIAMOND))) {
            return repairTag("diamond_tool_materials");
        }
        if (ingredient.test(new ItemStack(Items.NETHERITE_INGOT))) {
            return repairTag("netherite_tool_materials");
        }
        return null;
    }

    private static Repairable armorRepair(Holder<ArmorMaterial> material) {
        String path = material.unwrapKey().map(k -> k.location().getPath()).orElse("");
        return switch (path) {
            case "chainmail" -> repairTag("repairs_chain_armor");
            case "turtle" -> repairTag("repairs_turtle_helmet");
            case "armadillo" -> repairTag("repairs_wolf_armor");
            case "leather", "iron", "gold", "diamond", "netherite", "copper" -> repairTag("repairs_" + path + "_armor");
            default -> null;
        };
    }

    private static Equippable.Builder equippable(EquipmentSlot slot) {
        return Equippable.builder(Equippable.Slot.of(slot));
    }

    @SubscribeEvent
    static void onModifyDefaults(ModifyDefaultComponentsEvent event) {
        Map<Item, Consumable> special = consumables();
        Holder<SoundEvent> itemBreak = NativeCodecs.holder(SoundEvents.ITEM_BREAK);
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals("minecraft") || item == Items.AIR) {
                continue;
            }
            event.modify(item, b -> apply(item, b, special, itemBreak));
        }
    }

    private static <T> void set(DataComponentPatch.Builder b, net.minecraft.core.component.DataComponentType<T> type, T value) {
        if (NativeComponents.active(type) != null && value != null) {
            b.set(type, value);
        }
    }

    private static void apply(Item item, DataComponentPatch.Builder b, Map<Item, Consumable> special, Holder<SoundEvent> itemBreak) {
        var components = item.components();
        // COMMON_ITEM_COMPONENTS
        set(b, NativeComponents.BREAK_SOUND, item == Items.SHIELD ? NativeCodecs.holder(SoundEvents.SHIELD_BREAK)
            : item == Items.WOLF_ARMOR ? NativeCodecs.holder(SoundEvents.WOLF_ARMOR_BREAK) : itemBreak);
        set(b, NativeComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        // consumable, use_remainder, use_cooldown
        FoodProperties food = components.get(DataComponents.FOOD);
        Consumable consumable = special.get(item);
        if (consumable == null && food != null) {
            // Items native does not list: the same split native's Foods/Consumables made of the old food values.
            List<ConsumeEffect> effects = new ArrayList<>();
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                effects.add(new ApplyStatusEffectsConsumeEffect(effect.effect(), effect.probability()));
            }
            consumable = food(food.eatSeconds(), effects);
        }
        set(b, NativeComponents.CONSUMABLE, consumable);
        if (food != null && NativeComponents.active(NativeComponents.CONSUMABLE) != null) {
            FoodProperties nativeFood = new FoodProperties(food.nutrition(), food.saturation(), food.canAlwaysEat(), 1.6F, Optional.empty(), List.of());
            if (food.usingConvertsTo().isPresent() && special.get(item) == null) {
                set(b, NativeComponents.USE_REMAINDER, new UseRemainder(food.usingConvertsTo().get().copy()));
            }
            LEGACY_FOOD.put(item, food);
            NATIVE_FOOD.put(item, nativeFood);
            b.set(DataComponents.FOOD, nativeFood);
        }
        Item remainder = item == Items.MUSHROOM_STEW || item == Items.RABBIT_STEW || item == Items.BEETROOT_SOUP || item == Items.SUSPICIOUS_STEW
            ? Items.BOWL : item == Items.MILK_BUCKET ? Items.BUCKET : item == Items.POTION || item == Items.HONEY_BOTTLE ? Items.GLASS_BOTTLE : null;
        if (remainder != null) {
            set(b, NativeComponents.USE_REMAINDER, new UseRemainder(new ItemStack(remainder)));
        }
        if (item == Items.ENDER_PEARL || item == Items.CHORUS_FRUIT) {
            set(b, NativeComponents.USE_COOLDOWN, new UseCooldown(1.0F, Optional.empty()));
        } else if (item == Items.WIND_CHARGE) {
            set(b, NativeComponents.USE_COOLDOWN, new UseCooldown(0.5F, Optional.empty()));
        }
        // weapon, tool flag, repairable, enchantable
        if (item instanceof SwordItem) {
            set(b, NativeComponents.WEAPON, new Weapon(1, 0.0F));
        } else if (item instanceof DiggerItem) {
            set(b, NativeComponents.WEAPON, new Weapon(2, item instanceof AxeItem ? 5.0F : 0.0F));
        } else if (item instanceof TridentItem || item instanceof MaceItem) {
            set(b, NativeComponents.WEAPON, new Weapon(1, 0.0F));
        }
        // The tool flag of swords, tridents and maces: see ComponentExtras.canDestroyBlocksInCreative(ItemStack).
        if (item instanceof TieredItem tiered) {
            set(b, NativeComponents.REPAIRABLE, tierRepair(tiered));
        }
        int enchantValue = item.getEnchantmentValue(new ItemStack(item));
        if (enchantValue > 0) {
            set(b, NativeComponents.ENCHANTABLE, new Enchantable(enchantValue));
        }
        // equippable and the rest
        if (item instanceof AnimalArmorItem animal) {
            boolean wolf = animal.getBodyType() == AnimalArmorItem.BodyType.CANINE;
            set(b, NativeComponents.REPAIRABLE, wolf ? repairTag("repairs_wolf_armor") : null);
            Equippable.Builder e = equippable(EquipmentSlot.BODY).asset(asset(animal.getMaterial())).sheared(true);
            if (wolf) {
                e.sound(animal.getMaterial().value().equipSound())
                    .allowed(HolderSet.direct(EntityType.WOLF.builtInRegistryHolder()))
                    .shearSound(NativeCodecs.holder(SoundEvents.ARMOR_UNEQUIP_WOLF));
            } else {
                e.sound(NativeCodecs.holder(SoundEvents.HORSE_ARMOR))
                    .allowed(BuiltInRegistries.ENTITY_TYPE.getOrCreateTag(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("can_wear_horse_armor"))))
                    .damageOnHurt(false).shearSound(NativeCodecs.sound("entity.horse.armor.unequip"));
            }
            set(b, NativeComponents.EQUIPPABLE, e.build());
        } else if (item instanceof ArmorItem armor) {
            set(b, NativeComponents.EQUIPPABLE, equippable(armor.getEquipmentSlot()).sound(armor.getMaterial().value().equipSound())
                .asset(asset(armor.getMaterial())).build());
            set(b, NativeComponents.REPAIRABLE, armorRepair(armor.getMaterial()));
        } else if (item instanceof ElytraItem) {
            set(b, NativeComponents.EQUIPPABLE, equippable(EquipmentSlot.CHEST).sound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                .asset(ResourceLocation.withDefaultNamespace("elytra")).damageOnHurt(false).build());
            set(b, NativeComponents.REPAIRABLE, repairItem(Items.PHANTOM_MEMBRANE));
            set(b, NativeComponents.GLIDER, Unit.INSTANCE);
        } else if (item == Items.CARVED_PUMPKIN) {
            set(b, NativeComponents.EQUIPPABLE, equippable(EquipmentSlot.HEAD).swappable(false)
                .overlay(ResourceLocation.withDefaultNamespace("misc/pumpkinblur")).build());
        } else if (item instanceof BlockItem block && block.getBlock() instanceof AbstractSkullBlock) {
            set(b, NativeComponents.EQUIPPABLE, equippable(EquipmentSlot.HEAD).swappable(false).build());
        } else if (item instanceof BlockItem block && block.getBlock() instanceof WoolCarpetBlock carpet) {
            set(b, NativeComponents.EQUIPPABLE, equippable(EquipmentSlot.BODY).sound(SoundEvents.LLAMA_SWAG)
                .asset(ResourceLocation.withDefaultNamespace(carpet.getColor().getSerializedName() + "_carpet"))
                .allowed(HolderSet.direct(EntityType.LLAMA.builtInRegistryHolder(), EntityType.TRADER_LLAMA.builtInRegistryHolder()))
                .sheared(true).shearSound(NativeCodecs.sound("entity.llama.carpet.unequip")).build());
        } else if (item == Items.SADDLE) {
            set(b, NativeComponents.EQUIPPABLE, Equippable.builder(Equippable.Slot.SADDLE).sound(NativeCodecs.holder(SoundEvents.HORSE_SADDLE))
                .asset(ResourceLocation.withDefaultNamespace("saddle"))
                .allowed(BuiltInRegistries.ENTITY_TYPE.getOrCreateTag(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.withDefaultNamespace("can_equip_saddle"))))
                .equipOnInteract(true).sheared(true).shearSound(NativeCodecs.sound("item.saddle.unequip")).build());
        }
        if (item == Items.SHIELD) {
            set(b, NativeComponents.BLOCKS_ATTACKS, new BlocksAttacks(0.25F, 1.0F,
                List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                Optional.of(new LazyTagSet<>(DamageTypeTags.BYPASSES_SHIELD)),
                Optional.of(NativeCodecs.holder(SoundEvents.SHIELD_BLOCK)), Optional.of(NativeCodecs.holder(SoundEvents.SHIELD_BREAK))));
            set(b, NativeComponents.REPAIRABLE, repairTag("wooden_tool_materials"));
        }
        if (item == Items.MACE) {
            set(b, NativeComponents.REPAIRABLE, repairItem(Items.BREEZE_ROD));
        }
        if (item == Items.TOTEM_OF_UNDYING) {
            set(b, NativeComponents.DEATH_PROTECTION, DeathProtection.totemOfUndying());
        }
        if (components.has(DataComponents.FIRE_RESISTANT)) {
            set(b, NativeComponents.DAMAGE_RESISTANT, new DamageResistant(new LazyTagSet<>(DamageTypeTags.IS_FIRE)));
        } else if (item == Items.NETHER_STAR) {
            set(b, NativeComponents.DAMAGE_RESISTANT, new DamageResistant(new LazyTagSet<>(DamageTypeTags.IS_EXPLOSION)));
        }
        if (item instanceof DyeItem dye) {
            set(b, NativeComponents.DYE, dye.getDyeColor());
        }
        // Delayed native defaults: resolved against the loaded datapack registries when read.
        String trim = item == Items.REDSTONE ? "redstone" : item == Items.DIAMOND ? "diamond" : item == Items.EMERALD ? "emerald"
            : item == Items.LAPIS_LAZULI ? "lapis" : item == Items.QUARTZ ? "quartz" : item == Items.AMETHYST_SHARD ? "amethyst"
            : item == Items.IRON_INGOT ? "iron" : item == Items.COPPER_INGOT ? "copper" : item == Items.GOLD_INGOT ? "gold"
            : item == Items.NETHERITE_INGOT ? "netherite" : BuiltInRegistries.ITEM.getKey(item).getPath().equals("resin_brick") ? "resin" : null;
        if (trim != null) {
            set(b, NativeComponents.PROVIDES_TRIM_MATERIAL, new LazyHolder<>(ResourceKey.create(Registries.TRIM_MATERIAL,
                ResourceLocation.withDefaultNamespace(trim))));
        }
        if (item instanceof net.minecraft.world.item.BannerPatternItem pattern) {
            set(b, NativeComponents.PROVIDES_BANNER_PATTERNS,
                new com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.ProvidesBannerPatterns(new LazyTagSet<>(pattern.getBannerPattern())));
        }
        if (item == Items.TIPPED_ARROW) {
            set(b, NativeComponents.POTION_DURATION_SCALE, 0.125F);
        } else if (item == Items.LINGERING_POTION) {
            set(b, NativeComponents.POTION_DURATION_SCALE, 0.25F);
        }
    }
}
