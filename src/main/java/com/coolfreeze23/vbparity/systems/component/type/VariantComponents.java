package com.coolfreeze23.vbparity.systems.component.type;

import com.blackgear.platform.core.BuiltInCoreRegistry;
import com.blackgear.platform.core.api.RegistryKey;
import com.blackgear.vanillabackport.common.api.modules.mob_variant.VariantDataHolder;
import com.blackgear.vanillabackport.common.api.modules.mob_variant.VariantUtils;
import com.blackgear.vanillabackport.common.api.modules.sound_variant.SoundVariantHolder;
import com.blackgear.vanillabackport.common.api.modules.sound_variant.WolfSoundVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.cat.CatDataVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.chicken.ChickenVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.cow.CowVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.frog.FrogDataVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.ZombieNautilus;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.ZombieNautilusVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.pig.PigVariants;
import com.blackgear.vanillabackport.common.level.entities.mob.animal.wolf.WolfDataVariants;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.mixin.CatInvoker;
import com.coolfreeze23.vbparity.systems.component.mixin.TropicalFishInvoker;
import com.coolfreeze23.vbparity.systems.component.mixin.WolfInvoker;
import com.coolfreeze23.vbparity.variants.SoundVariants;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.FrogVariant;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.WolfVariant;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.entity.decoration.Painting;
import net.minecraft.world.entity.decoration.PaintingVariant;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's entity-variant data components ({@code cow/variant}, {@code sheep/color}, ...). Natively an entity
 * spawned from an item (spawn egg, bucket, painting, armor stand, boat, minecart) takes these components from the stack
 * ({@code Entity.applyComponentsFromItemStack}), and axolotl, salmon and tropical fish buckets get theirs written on pickup.
 * <p>
 * The values use the current game's codecs: registry ids for registry variants (for VanillaBackport's own variant
 * registries an id that is not registered is ignored at spawn), enum names for the enum ones.
 */
public final class VariantComponents {
    private static final List<Binding<?>> BINDINGS = new ArrayList<>();

    public static DataComponentType<Holder<VillagerType>> VILLAGER_VARIANT;
    public static DataComponentType<ResourceLocation> WOLF_VARIANT;
    public static DataComponentType<ResourceLocation> WOLF_SOUND_VARIANT;
    public static DataComponentType<DyeColor> WOLF_COLLAR;
    public static DataComponentType<Fox.Type> FOX_VARIANT;
    public static DataComponentType<SalmonSize> SALMON_SIZE;
    public static DataComponentType<Parrot.Variant> PARROT_VARIANT;
    public static DataComponentType<TropicalFish.Pattern> TROPICAL_FISH_PATTERN;
    public static DataComponentType<DyeColor> TROPICAL_FISH_BASE_COLOR;
    public static DataComponentType<DyeColor> TROPICAL_FISH_PATTERN_COLOR;
    public static DataComponentType<MushroomCow.MushroomType> MOOSHROOM_VARIANT;
    public static DataComponentType<Rabbit.Variant> RABBIT_VARIANT;
    public static DataComponentType<ResourceLocation> PIG_VARIANT;
    public static DataComponentType<ResourceLocation> PIG_SOUND_VARIANT;
    public static DataComponentType<ResourceLocation> COW_VARIANT;
    public static DataComponentType<ResourceLocation> COW_SOUND_VARIANT;
    public static DataComponentType<ResourceLocation> CHICKEN_SOUND_VARIANT;
    public static DataComponentType<ResourceLocation> ZOMBIE_NAUTILUS_VARIANT;
    public static DataComponentType<ResourceLocation> FROG_VARIANT;
    public static DataComponentType<Variant> HORSE_VARIANT;
    public static DataComponentType<Holder<PaintingVariant>> PAINTING_VARIANT;
    public static DataComponentType<Llama.Variant> LLAMA_VARIANT;
    public static DataComponentType<Axolotl.Variant> AXOLOTL_VARIANT;
    public static DataComponentType<ResourceLocation> CAT_VARIANT;
    public static DataComponentType<ResourceLocation> CAT_SOUND_VARIANT;
    public static DataComponentType<DyeColor> CAT_COLLAR;
    public static DataComponentType<DyeColor> SHEEP_COLOR;
    public static DataComponentType<DyeColor> SHULKER_COLOR;

    private VariantComponents() {
    }

    /** Native {@code Salmon.Variant}, bound to the animals package's salmon sizes (PAS-GW-05). */
    public enum SalmonSize implements StringRepresentable {
        SMALL("small"), MEDIUM("medium"), LARGE("large");

        public static final Codec<SalmonSize> CODEC = StringRepresentable.fromEnum(SalmonSize::values);
        private final String name;

        SalmonSize(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    private record Binding<T>(DataComponentType<T> type, Predicate<Entity> applies, BiConsumer<Entity, T> set,
                              Function<Entity, T> get) {
        void apply(Entity entity, DataComponentMap components) {
            T value = components.get(this.type);
            if (value != null && this.applies.test(entity)) {
                this.set.accept(entity, value);
            }
        }
    }

    private static <T> DataComponentType<T> enumType(String id, Codec<T> codec, StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, T> stream) {
        return NativeComponents.add(id, b -> b.persistent(codec).networkSynchronized(stream));
    }

    private static DataComponentType<ResourceLocation> idType(String id) {
        return NativeComponents.add(id, b -> b.persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC));
    }

    private static DataComponentType<DyeColor> dyeType(String id) {
        return NativeComponents.add(id, b -> b.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));
    }

    private static <T> void bind(DataComponentType<T> type, Predicate<Entity> applies, BiConsumer<Entity, T> set, Function<Entity, T> get) {
        BINDINGS.add(new Binding<>(type, applies, set, get));
    }

    /** Declares the types (called from NativeComponents' static init) and their entity bindings. */
    public static void declare() {
        // villager/variant belongs to the village package (VillageData), which registers it and applies it from spawn eggs.
        WOLF_VARIANT = idType("wolf/variant");
        WOLF_SOUND_VARIANT = idType("wolf/sound_variant");
        WOLF_COLLAR = dyeType("wolf/collar");
        FOX_VARIANT = enumType("fox/variant", Fox.Type.CODEC, NeoForgeStreamCodecs.enumCodec(Fox.Type.class));
        SALMON_SIZE = enumType("salmon/size", SalmonSize.CODEC, NeoForgeStreamCodecs.enumCodec(SalmonSize.class));
        PARROT_VARIANT = enumType("parrot/variant", Parrot.Variant.CODEC, NeoForgeStreamCodecs.enumCodec(Parrot.Variant.class));
        TROPICAL_FISH_PATTERN = enumType("tropical_fish/pattern", TropicalFish.Pattern.CODEC, NeoForgeStreamCodecs.enumCodec(TropicalFish.Pattern.class));
        TROPICAL_FISH_BASE_COLOR = dyeType("tropical_fish/base_color");
        TROPICAL_FISH_PATTERN_COLOR = dyeType("tropical_fish/pattern_color");
        MOOSHROOM_VARIANT = enumType("mooshroom/variant", MushroomCow.MushroomType.CODEC, NeoForgeStreamCodecs.enumCodec(MushroomCow.MushroomType.class));
        RABBIT_VARIANT = enumType("rabbit/variant", Rabbit.Variant.CODEC, NeoForgeStreamCodecs.enumCodec(Rabbit.Variant.class));
        PIG_VARIANT = idType("pig/variant");
        PIG_SOUND_VARIANT = idType("pig/sound_variant");
        COW_VARIANT = idType("cow/variant");
        COW_SOUND_VARIANT = idType("cow/sound_variant");
        CHICKEN_SOUND_VARIANT = idType("chicken/sound_variant");
        ZOMBIE_NAUTILUS_VARIANT = idType("zombie_nautilus/variant");
        FROG_VARIANT = idType("frog/variant");
        HORSE_VARIANT = enumType("horse/variant", Variant.CODEC, NeoForgeStreamCodecs.enumCodec(Variant.class));
        PAINTING_VARIANT = NativeComponents.add("painting/variant",
            b -> b.persistent(PaintingVariant.CODEC).networkSynchronized(PaintingVariant.STREAM_CODEC));
        LLAMA_VARIANT = enumType("llama/variant", Llama.Variant.CODEC, NeoForgeStreamCodecs.enumCodec(Llama.Variant.class));
        AXOLOTL_VARIANT = enumType("axolotl/variant", Axolotl.Variant.CODEC, NeoForgeStreamCodecs.enumCodec(Axolotl.Variant.class));
        CAT_VARIANT = idType("cat/variant");
        CAT_SOUND_VARIANT = idType("cat/sound_variant");
        CAT_COLLAR = dyeType("cat/collar");
        SHEEP_COLOR = dyeType("sheep/color");
        SHULKER_COLOR = dyeType("shulker/color");

        bind(WOLF_VARIANT, e -> e instanceof Wolf, (e, id) -> {
            Wolf wolf = (Wolf) e;
            wolf.registryAccess().registry(Registries.WOLF_VARIANT)
                .flatMap(r -> r.getHolder(ResourceKey.create(Registries.WOLF_VARIANT, id)))
                .ifPresent(wolf::setVariant);
            setVbVariant(e, WolfDataVariants.REGISTRIES, id);
        }, e -> vbVariant(e, WolfDataVariants.REGISTRIES, () -> ((Wolf) e).getVariant().unwrapKey().map(ResourceKey::location).orElse(null)));
        bind(WOLF_SOUND_VARIANT, e -> e instanceof Wolf && e instanceof SoundVariantHolder<?>, (e, id) -> {
            if (WolfSoundVariants.REGISTRIES.contains(id)) {
                ((SoundVariantHolder<Object>) e).vb$setSoundVariant(WolfSoundVariants.REGISTRIES.get(id));
            }
        }, e -> {
            Object v = ((SoundVariantHolder<?>) e).vb$getSoundVariant();
            return v != null ? WolfSoundVariants.REGISTRIES.getKey((com.blackgear.vanillabackport.common.api.modules.sound_variant.WolfSoundVariant) v) : null;
        });
        bind(WOLF_COLLAR, e -> e instanceof Wolf, (e, c) -> ((WolfInvoker) e).vbp$setCollarColor(c), e -> ((Wolf) e).getCollarColor());
        bind(FOX_VARIANT, e -> e instanceof Fox, (e, v) -> ((Fox) e).setVariant(v), e -> ((Fox) e).getVariant());
        bind(SALMON_SIZE, e -> e instanceof net.minecraft.world.entity.animal.Salmon && com.coolfreeze23.vbparity.animals.water.SalmonSize.on(),
            (e, v) -> ((com.coolfreeze23.vbparity.animals.water.SalmonSize.Holder) e).vbp$setSize(com.coolfreeze23.vbparity.animals.water.SalmonSize.byName(v.getSerializedName())),
            e -> SalmonSize.values()[((com.coolfreeze23.vbparity.animals.water.SalmonSize.Holder) e).vbp$getSize().id()]);
        bind(PARROT_VARIANT, e -> e instanceof Parrot, (e, v) -> ((Parrot) e).setVariant(v), e -> ((Parrot) e).getVariant());
        bind(TROPICAL_FISH_PATTERN, e -> e instanceof TropicalFish, (e, v) -> {
            TropicalFish fish = (TropicalFish) e;
            ((TropicalFishInvoker) fish).vbp$setPackedVariant(TropicalFishInvoker.vbp$packVariant(v, fish.getBaseColor(), fish.getPatternColor()));
        }, e -> ((TropicalFish) e).getVariant());
        bind(TROPICAL_FISH_BASE_COLOR, e -> e instanceof TropicalFish, (e, c) -> {
            TropicalFish fish = (TropicalFish) e;
            ((TropicalFishInvoker) fish).vbp$setPackedVariant(TropicalFishInvoker.vbp$packVariant(fish.getVariant(), c, fish.getPatternColor()));
        }, e -> ((TropicalFish) e).getBaseColor());
        bind(TROPICAL_FISH_PATTERN_COLOR, e -> e instanceof TropicalFish, (e, c) -> {
            TropicalFish fish = (TropicalFish) e;
            ((TropicalFishInvoker) fish).vbp$setPackedVariant(TropicalFishInvoker.vbp$packVariant(fish.getVariant(), fish.getBaseColor(), c));
        }, e -> ((TropicalFish) e).getPatternColor());
        bind(MOOSHROOM_VARIANT, e -> e instanceof MushroomCow, (e, v) -> ((MushroomCow) e).setVariant(v), e -> ((MushroomCow) e).getVariant());
        bind(RABBIT_VARIANT, e -> e instanceof Rabbit, (e, v) -> ((Rabbit) e).setVariant(v), e -> ((Rabbit) e).getVariant());
        bind(PIG_VARIANT, e -> e instanceof Pig, (e, id) -> setVbVariant(e, PigVariants.REGISTRIES, id), e -> vbVariant(e, PigVariants.REGISTRIES, () -> null));
        bind(PIG_SOUND_VARIANT, e -> e instanceof Pig, (e, id) -> SoundVariants.PIG.setId(e, id), e -> SoundVariants.PIG.getId(e));
        bind(COW_VARIANT, e -> e instanceof Cow && !(e instanceof MushroomCow), (e, id) -> setVbVariant(e, CowVariants.REGISTRIES, id),
            e -> vbVariant(e, CowVariants.REGISTRIES, () -> null));
        bind(COW_SOUND_VARIANT, e -> e instanceof Cow && !(e instanceof MushroomCow), (e, id) -> SoundVariants.COW.setId(e, id), e -> SoundVariants.COW.getId(e));
        bind(CHICKEN_SOUND_VARIANT, e -> e instanceof Chicken, (e, id) -> SoundVariants.CHICKEN.setId(e, id), e -> SoundVariants.CHICKEN.getId(e));
        bind(ZOMBIE_NAUTILUS_VARIANT, e -> e instanceof ZombieNautilus, (e, id) -> setVbVariant(e, ZombieNautilusVariants.REGISTRIES, id),
            e -> vbVariant(e, ZombieNautilusVariants.REGISTRIES, () -> null));
        bind(FROG_VARIANT, e -> e instanceof Frog, (e, id) -> {
            BuiltInRegistries.FROG_VARIANT.getHolder(id).ifPresent(((Frog) e)::setVariant);
            setVbVariant(e, FrogDataVariants.REGISTRIES, id);
        }, e -> vbVariant(e, FrogDataVariants.REGISTRIES, () -> ((Frog) e).getVariant().unwrapKey().map(ResourceKey::location).orElse(null)));
        bind(HORSE_VARIANT, e -> e instanceof Horse, (e, v) -> ((Horse) e).setVariant(v), e -> ((Horse) e).getVariant());
        bind(PAINTING_VARIANT, e -> e instanceof Painting, (e, v) -> ((Painting) e).setVariant(v), e -> ((Painting) e).getVariant());
        bind(LLAMA_VARIANT, e -> e instanceof Llama, (e, v) -> ((Llama) e).setVariant(v), e -> ((Llama) e).getVariant());
        bind(AXOLOTL_VARIANT, e -> e instanceof Axolotl, (e, v) -> ((Axolotl) e).setVariant(v), e -> ((Axolotl) e).getVariant());
        bind(CAT_VARIANT, e -> e instanceof Cat, (e, id) -> {
            BuiltInRegistries.CAT_VARIANT.getHolder(id).ifPresent(((Cat) e)::setVariant);
            setVbVariant(e, CatDataVariants.REGISTRIES, id);
        }, e -> vbVariant(e, CatDataVariants.REGISTRIES, () -> ((Cat) e).getVariant().unwrapKey().map(ResourceKey::location).orElse(null)));
        bind(CAT_SOUND_VARIANT, e -> e instanceof Cat, (e, id) -> SoundVariants.CAT.setId(e, id), e -> SoundVariants.CAT.getId(e));
        bind(CAT_COLLAR, e -> e instanceof Cat, (e, c) -> ((CatInvoker) e).vbp$setCollarColor(c), e -> ((Cat) e).getCollarColor());
        bind(SHEEP_COLOR, e -> e instanceof Sheep, (e, c) -> ((Sheep) e).setColor(c), e -> ((Sheep) e).getColor());
        bind(SHULKER_COLOR, e -> e instanceof Shulker, (e, c) -> ((Shulker) e).setVariant(Optional.of(c)), e -> ((Shulker) e).getVariant().orElse(null));
    }

    @SuppressWarnings("unchecked")
    private static <T> void setVbVariant(Entity entity, BuiltInCoreRegistry<T> registry, ResourceLocation id) {
        if (entity instanceof VariantDataHolder<?> holder && registry.contains(id)) {
            ((VariantDataHolder<T>) holder).setVariantData(registry.get(id));
        }
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static <T> ResourceLocation vbVariant(Entity entity, BuiltInCoreRegistry<T> registry, java.util.function.Supplier<ResourceLocation> fallback) {
        if (entity instanceof VariantDataHolder<?> holder) {
            Optional<T> data = ((VariantDataHolder<T>) holder).getVariantData();
            if (data.isPresent()) {
                return registry.getKey(data.get());
            }
        }
        return fallback.get();
    }

    /** Native {@code applyImplicitComponents} for the variant components; the chicken one is VanillaBackport's type. */
    public static void applyAll(Entity entity, ItemStack stack) {
        DataComponentMap components = stack.getComponents();
        for (Binding<?> binding : BINDINGS) {
            if (NativeComponents.active(binding.type) != null) {
                binding.apply(entity, components);
            }
        }
        applyChickenVariant(entity, stack);
        if (entity instanceof com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube
            && NativeComponents.active(NativeComponents.SULFUR_CUBE_CONTENT) != null) {
            SulfurCubeContent content = stack.get(NativeComponents.SULFUR_CUBE_CONTENT);
            if (content != null && !content.absorbedBlockItemStack().isEmpty()) {
                ((com.coolfreeze23.vbparity.systems.component.mixin.SulfurCubeInvoker) entity).vbp$equipItem(content.absorbedBlockItemStack().copy());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static void applyChickenVariant(Entity entity, ItemStack stack) {
        if (!(entity instanceof Chicken)) {
            return;
        }
        DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.withDefaultNamespace("chicken/variant"));
        if (type != null && stack.get(type) instanceof RegistryKey<?> key) {
            setVbVariant(entity, ChickenVariants.REGISTRIES, key.location());
        }
    }

    /** The entity's current value for a variant component, as native {@code Entity.get(type)}; null when it has none. */
    @SuppressWarnings("unchecked")
    @Nullable
    public static <T> T get(Entity entity, DataComponentType<T> type) {
        for (Binding<?> binding : BINDINGS) {
            if (binding.type == type && binding.applies.test(entity)) {
                return ((Binding<T>) binding).get.apply(entity);
            }
        }
        return null;
    }

    /** Native {@code bucket.copyFrom(type, entity)}. */
    public static <T> void copyTo(ItemStack bucket, Entity entity, DataComponentType<T> type) {
        if (NativeComponents.active(type) == null) {
            return;
        }
        T value = get(entity, type);
        if (value != null) {
            bucket.set(type, value);
        }
    }
}
