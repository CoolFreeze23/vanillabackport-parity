package com.coolfreeze23.vbparity.systems.entity;

import com.blackgear.vanillabackport.common.level.entities.boat.CustomBoat;
import com.blackgear.vanillabackport.common.level.entities.boat.CustomBoatBehavior;
import com.blackgear.vanillabackport.common.level.entities.boat.CustomChestBoat;
import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.entity.mixin.EntityTypeFieldAccessor;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-30. The current game's split entity types: one boat and one chest boat type per wood (26.2 {@code EntityTypes.OAK_BOAT}
 * ... {@code BAMBOO_CHEST_RAFT}, {@code PALE_OAK_BOAT}; 26.3 {@code POPLAR_BOAT}), {@code splash_potion} and
 * {@code lingering_potion}, plus {@code mannequin}.
 * <p>
 * The 1.21.1 types ({@code boat}, {@code chest_boat}, {@code potion}) and VB's {@code custom_boat} / {@code custom_chest_boat}
 * stay registered so old saves and other mods' code keep working. With {@code native_entity_types} on, a boat or potion of
 * one of those types is switched to its native type before it joins a level (fresh spawn: {@code ServerLevel.addEntity};
 * load from NBT: {@code Entity.load}), so every boat item, dispenser, witch, player throw and mod path ends up with the
 * native type without hooking each one. The entity object stays the same (only its final {@code type} field changes, and
 * only while it is not in a level yet), so callers holding it are unaffected. Each id is registered only if absent; a wood
 * whose native id another mod already owns is left on the old type.
 */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NativeEntityTypes {
    public static final ResourceLocation VB_PALE_OAK = ResourceLocation.withDefaultNamespace("pale_oak");
    public static final ResourceLocation VB_POPLAR = ResourceLocation.withDefaultNamespace("poplar");

    /** Our registered types (only those we registered ourselves). */
    private static final Map<Boat.Type, EntityType<?>> BOAT_BY_WOOD = new EnumMapLike<>();
    private static final Map<Boat.Type, EntityType<?>> CHEST_BY_WOOD = new EnumMapLike<>();
    private static final Map<ResourceLocation, EntityType<?>> CUSTOM_BOAT_BY_WOOD = new HashMap<>();
    private static final Map<ResourceLocation, EntityType<?>> CUSTOM_CHEST_BY_WOOD = new HashMap<>();
    private static final Map<EntityType<?>, Boat.Type> WOOD_OF_TYPE = new IdentityHashMap<>();
    private static final Map<EntityType<?>, ResourceLocation> CUSTOM_WOOD_OF_TYPE = new IdentityHashMap<>();
    private static final Map<EntityType<?>, Boolean> CHEST_TYPES = new IdentityHashMap<>();
    @Nullable
    public static EntityType<ThrownPotion> SPLASH_POTION;
    @Nullable
    public static EntityType<ThrownPotion> LINGERING_POTION;
    @Nullable
    public static EntityType<Mannequin> MANNEQUIN;

    private NativeEntityTypes() {
    }

    /** Native wood → id name of the boat entity. */
    private static String boatName(String wood, boolean raft, boolean chest) {
        if (raft) {
            return chest ? wood + "_chest_raft" : wood + "_raft";
        }
        return chest ? wood + "_chest_boat" : wood + "_boat";
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS)) {
            event.register(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "resolvable_profile"),
                () -> Mannequin.PROFILE_SERIALIZER);
            return;
        }
        if (!event.getRegistryKey().equals(Registries.ENTITY_TYPE)) {
            return;
        }
        Map<String, Boat.Type> woods = new LinkedHashMap<>();
        woods.put("oak", Boat.Type.OAK);
        woods.put("spruce", Boat.Type.SPRUCE);
        woods.put("birch", Boat.Type.BIRCH);
        woods.put("jungle", Boat.Type.JUNGLE);
        woods.put("acacia", Boat.Type.ACACIA);
        woods.put("cherry", Boat.Type.CHERRY);
        woods.put("dark_oak", Boat.Type.DARK_OAK);
        woods.put("mangrove", Boat.Type.MANGROVE);
        woods.put("bamboo", Boat.Type.BAMBOO);
        for (Map.Entry<String, Boat.Type> e : woods.entrySet()) {
            Boat.Type wood = e.getValue();
            boolean raft = wood.isRaft();
            EntityType<?> boat = register(event, boatName(e.getKey(), raft, false),
                EntityType.Builder.<Boat>of((type, level) -> withWood(new Boat(type, level), wood), MobCategory.MISC));
            if (boat != null) {
                BOAT_BY_WOOD.put(wood, boat);
                WOOD_OF_TYPE.put(boat, wood);
            }
            EntityType<?> chest = register(event, boatName(e.getKey(), raft, true),
                EntityType.Builder.<ChestBoat>of((type, level) -> withWood(new ChestBoat(type, level), wood), MobCategory.MISC));
            if (chest != null) {
                CHEST_BY_WOOD.put(wood, chest);
                WOOD_OF_TYPE.put(chest, wood);
                CHEST_TYPES.put(chest, true);
            }
        }
        for (ResourceLocation wood : new ResourceLocation[] {VB_PALE_OAK, VB_POPLAR}) {
            EntityType<?> boat = register(event, wood.getPath() + "_boat",
                EntityType.Builder.<CustomBoat>of((type, level) -> withCustomWood(new CustomBoat(type, level), wood), MobCategory.MISC));
            if (boat != null) {
                CUSTOM_BOAT_BY_WOOD.put(wood, boat);
                CUSTOM_WOOD_OF_TYPE.put(boat, wood);
            }
            EntityType<?> chest = register(event, wood.getPath() + "_chest_boat",
                EntityType.Builder.<CustomChestBoat>of((type, level) -> withCustomWood(new CustomChestBoat(type, level), wood), MobCategory.MISC));
            if (chest != null) {
                CUSTOM_CHEST_BY_WOOD.put(wood, chest);
                CUSTOM_WOOD_OF_TYPE.put(chest, wood);
                CHEST_TYPES.put(chest, true);
            }
        }
        SPLASH_POTION = potion(event, "splash_potion");
        LINGERING_POTION = potion(event, "lingering_potion");
        MANNEQUIN = registerTyped(event, "mannequin", EntityType.Builder.<Mannequin>of(Mannequin::new, MobCategory.MISC)
            .sized(0.6F, 1.8F)
            .eyeHeight(1.62F)
            .vehicleAttachment(Mannequin.DEFAULT_VEHICLE_ATTACHMENT)
            .clientTrackingRange(32)
            .updateInterval(2));
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static EntityType<ThrownPotion> potion(RegisterEvent event, String name) {
        return registerTyped(event, name, EntityType.Builder.<ThrownPotion>of(ThrownPotion::new, MobCategory.MISC)
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10));
    }

    @Nullable
    private static <T extends Boat> EntityType<T> register(RegisterEvent event, String name, EntityType.Builder<T> builder) {
        return registerTyped(event, name, builder.sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10));
    }

    @Nullable
    private static <T extends Entity> EntityType<T> registerTyped(RegisterEvent event, String name, EntityType.Builder<T> builder) {
        ResourceLocation id = ResourceLocation.withDefaultNamespace(name);
        if (BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            VBParity.LOG.info("Entity type {} is already registered by another mod; using it as it is", id);
            return null;
        }
        EntityType<T> type = builder.build(name);
        event.register(Registries.ENTITY_TYPE, id, () -> type);
        return type;
    }

    private static <T extends Boat> T withWood(T boat, Boat.Type wood) {
        boat.setVariant(wood);
        return boat;
    }

    private static <T extends Boat & CustomBoatBehavior> T withCustomWood(T boat, ResourceLocation wood) {
        if (boat instanceof CustomBoat b) {
            b.setBoatType(wood);
        } else if (boat instanceof CustomChestBoat b) {
            b.setBoatType(wood);
        }
        return boat;
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        if (MANNEQUIN != null) {
            event.put(MANNEQUIN, Mannequin.createAttributes().build());
        }
    }

    @SubscribeEvent
    public static void onCapabilities(RegisterCapabilitiesEvent event) {
        for (EntityType<?> type : CHEST_TYPES.keySet()) {
            @SuppressWarnings("unchecked")
            EntityType<ChestBoat> chest = (EntityType<ChestBoat>) type;
            event.registerEntity(Capabilities.ItemHandler.ENTITY, chest, (entity, ctx) -> new InvWrapper(entity));
            event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, chest, (entity, ctx) -> new InvWrapper(entity));
        }
    }

    // ---- variant lock (native types have no variant) ----

    /** The wood a native per-wood type fixes, or null for every other type. */
    @Nullable
    public static Boat.Type fixedWood(EntityType<?> type) {
        return WOOD_OF_TYPE.get(type);
    }

    @Nullable
    public static ResourceLocation fixedCustomWood(EntityType<?> type) {
        return CUSTOM_WOOD_OF_TYPE.get(type);
    }

    public static boolean isSplash(EntityType<?> type) {
        return type == SPLASH_POTION && type != null;
    }

    public static boolean isLingering(EntityType<?> type) {
        return type == LINGERING_POTION && type != null;
    }

    public static Map<Boat.Type, EntityType<?>> boatTypes() {
        return BOAT_BY_WOOD;
    }

    public static Map<Boat.Type, EntityType<?>> chestBoatTypes() {
        return CHEST_BY_WOOD;
    }

    public static Map<ResourceLocation, EntityType<?>> customBoatTypes() {
        return CUSTOM_BOAT_BY_WOOD;
    }

    public static Map<ResourceLocation, EntityType<?>> customChestBoatTypes() {
        return CUSTOM_CHEST_BY_WOOD;
    }

    // ---- remap of old types ----

    /** The native type for an entity of an old shared type, or null to keep it. */
    @Nullable
    public static EntityType<?> nativeTypeFor(Entity entity) {
        EntityType<?> type = entity.getType();
        if (type == EntityType.BOAT && entity instanceof Boat boat) {
            return BOAT_BY_WOOD.get(boat.getVariant());
        }
        if (type == EntityType.CHEST_BOAT && entity instanceof Boat boat) {
            return CHEST_BY_WOOD.get(boat.getVariant());
        }
        if (type == EntityType.POTION && entity instanceof ThrownPotion potion) {
            return potion.getItem().is(Items.LINGERING_POTION) ? LINGERING_POTION : SPLASH_POTION;
        }
        if (entity instanceof CustomBoatBehavior custom) {
            ResourceLocation id = custom.getBoatType().id();
            if (entity instanceof CustomChestBoat) {
                return type == customChestType() ? CUSTOM_CHEST_BY_WOOD.get(id) : null;
            }
            if (entity instanceof CustomBoat) {
                return type == customBoatType() ? CUSTOM_BOAT_BY_WOOD.get(id) : null;
            }
        }
        return null;
    }

    @Nullable
    private static EntityType<?> customBoatType() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.withDefaultNamespace("custom_boat")).orElse(null);
    }

    @Nullable
    private static EntityType<?> customChestType() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.withDefaultNamespace("custom_chest_boat")).orElse(null);
    }

    /**
     * Switches an old-type boat or potion to its native type, on the server, while the entity is not in a level. Returns
     * true when the type changed.
     */
    public static boolean remap(Entity entity) {
        if (!ParityConfig.NATIVE_ENTITY_TYPES.get()) {
            return false;
        }
        Level level = entity.level();
        if (level == null || level.isClientSide() || entity.isAddedToLevel()) {
            return false;
        }
        EntityType<?> target = nativeTypeFor(entity);
        if (target == null || target == entity.getType()) {
            return false;
        }
        ((EntityTypeFieldAccessor) entity).vbp$setType(target);
        return true;
    }

    /** Small insertion-ordered map keyed by enum constants (Boat.Type is extensible, so no EnumMap). */
    private static final class EnumMapLike<K, V> extends LinkedHashMap<K, V> {
    }
}
