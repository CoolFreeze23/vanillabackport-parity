package com.coolfreeze23.vbparity.systems.entity;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Port of the current game's {@code minecraft:mannequin} (26.2 {@code world.entity.decoration.Mannequin} over
 * {@code world.entity.Avatar}): a player-shaped living entity with a profile (skin), hidden skin layers, main hand, pose,
 * {@code immovable} and a description line shown below its name. NBT keys and codecs as native ({@code profile},
 * {@code hidden_layers}, {@code main_hand}, {@code pose}, {@code immovable}, {@code description}, {@code hide_description},
 * and the native {@code equipment} map for what it holds and wears). Attributes are the plain living ones, as native
 * {@code DefaultAttributes}; it takes damage and dies like any living entity and has an empty loot table.
 */
public class Mannequin extends LivingEntity {
    public static final EntityDataSerializer<ResolvableProfile> PROFILE_SERIALIZER = EntityDataSerializer.forValueType(ResolvableProfile.STREAM_CODEC);
    public static final Vec3 DEFAULT_VEHICLE_ATTACHMENT = new Vec3(0.0, 0.6, 0.0);
    public static final HumanoidArm DEFAULT_MAIN_HAND = HumanoidArm.RIGHT;
    protected static final EntityDimensions STANDING_DIMENSIONS = EntityDimensions.scalable(0.6F, 1.8F)
        .withEyeHeight(1.62F)
        .withAttachments(EntityAttachments.builder().attach(EntityAttachment.VEHICLE, DEFAULT_VEHICLE_ATTACHMENT));
    protected static final Map<Pose, EntityDimensions> POSES = ImmutableMap.<Pose, EntityDimensions>builder()
        .put(Pose.STANDING, STANDING_DIMENSIONS)
        .put(Pose.SLEEPING, SLEEPING_DIMENSIONS)
        .put(Pose.FALL_FLYING, EntityDimensions.scalable(0.6F, 0.6F).withEyeHeight(0.4F))
        .put(Pose.SWIMMING, EntityDimensions.scalable(0.6F, 0.6F).withEyeHeight(0.4F))
        .put(Pose.SPIN_ATTACK, EntityDimensions.scalable(0.6F, 0.6F).withEyeHeight(0.4F))
        .put(Pose.CROUCHING, EntityDimensions.scalable(0.6F, 1.5F)
            .withEyeHeight(1.27F)
            .withAttachments(EntityAttachments.builder().attach(EntityAttachment.VEHICLE, DEFAULT_VEHICLE_ATTACHMENT)))
        .put(Pose.DYING, EntityDimensions.fixed(0.2F, 0.2F).withEyeHeight(1.62F))
        .build();
    protected static final EntityDataAccessor<Byte> DATA_PLAYER_MAIN_HAND = SynchedEntityData.defineId(Mannequin.class, EntityDataSerializers.BYTE);
    protected static final EntityDataAccessor<Byte> DATA_PLAYER_MODE_CUSTOMISATION = SynchedEntityData.defineId(Mannequin.class, EntityDataSerializers.BYTE);
    protected static final EntityDataAccessor<ResolvableProfile> DATA_PROFILE = SynchedEntityData.defineId(Mannequin.class, PROFILE_SERIALIZER);
    private static final EntityDataAccessor<Boolean> DATA_IMMOVABLE = SynchedEntityData.defineId(Mannequin.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<Component>> DATA_DESCRIPTION = SynchedEntityData.defineId(Mannequin.class, EntityDataSerializers.OPTIONAL_COMPONENT);
    public static final byte ALL_LAYERS = (byte) Arrays.stream(PlayerModelPart.values()).mapToInt(PlayerModelPart::getMask).reduce(0, (a, b) -> a | b);
    private static final Set<Pose> VALID_POSES = Set.of(Pose.STANDING, Pose.CROUCHING, Pose.SWIMMING, Pose.FALL_FLYING, Pose.SLEEPING);
    /** Native {@code Pose.CODEC} (lower-case names); 1.21.1 has no pose codec. */
    public static final Codec<Pose> ANY_POSE_CODEC = Codec.STRING.comapFlatMap(
        name -> Arrays.stream(Pose.values()).filter(p -> p.name().toLowerCase(java.util.Locale.ROOT).equals(name)).findFirst()
            .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown pose: " + name)),
        p -> p.name().toLowerCase(java.util.Locale.ROOT));
    public static final Codec<Pose> POSE_CODEC = ANY_POSE_CODEC.validate(pose -> VALID_POSES.contains(pose)
        ? DataResult.success(pose) : DataResult.error(() -> "Invalid pose: " + pose.name().toLowerCase(java.util.Locale.ROOT)));
    private static final Codec<PlayerModelPart> PART_CODEC = Codec.STRING.comapFlatMap(
        name -> Arrays.stream(PlayerModelPart.values()).filter(p -> p.getId().equals(name)).findFirst()
            .map(DataResult::success).orElseGet(() -> DataResult.error(() -> "Unknown model part: " + name)),
        PlayerModelPart::getId);
    private static final Codec<Byte> LAYERS_CODEC = PART_CODEC.listOf().xmap(
        list -> (byte) list.stream().mapToInt(PlayerModelPart::getMask).reduce(ALL_LAYERS, (a, b) -> a & ~b),
        mask -> Arrays.stream(PlayerModelPart.values()).filter(part -> (mask & part.getMask()) == 0).toList());
    public static final ResolvableProfile DEFAULT_PROFILE = new ResolvableProfile(Optional.empty(), Optional.empty(), new com.mojang.authlib.properties.PropertyMap());
    private static final Component DEFAULT_DESCRIPTION = Component.translatable("entity.minecraft.mannequin.label");
    private static final List<EquipmentSlot> SAVED_SLOTS = List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET,
        EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.BODY);

    private final NonNullList<ItemStack> handItems = NonNullList.withSize(2, ItemStack.EMPTY);
    private final NonNullList<ItemStack> armorItems = NonNullList.withSize(4, ItemStack.EMPTY);
    private ItemStack bodyItem = ItemStack.EMPTY;
    private Component description = DEFAULT_DESCRIPTION;
    private boolean hideDescription = false;

    public Mannequin(EntityType<? extends Mannequin> type, Level level) {
        super(type, level);
        this.entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, ALL_LAYERS);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PLAYER_MAIN_HAND, (byte) DEFAULT_MAIN_HAND.getId());
        builder.define(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0);
        builder.define(DATA_PROFILE, DEFAULT_PROFILE);
        builder.define(DATA_IMMOVABLE, false);
        builder.define(DATA_DESCRIPTION, Optional.of(DEFAULT_DESCRIPTION));
    }

    @Override
    public HumanoidArm getMainArm() {
        return this.entityData.get(DATA_PLAYER_MAIN_HAND) == HumanoidArm.LEFT.getId() ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
    }

    public void setMainArm(HumanoidArm arm) {
        this.entityData.set(DATA_PLAYER_MAIN_HAND, (byte) arm.getId());
    }

    public boolean isModelPartShown(PlayerModelPart part) {
        return (this.entityData.get(DATA_PLAYER_MODE_CUSTOMISATION) & part.getMask()) == part.getMask();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return POSES.getOrDefault(pose, STANDING_DIMENSIONS);
    }

    public ResolvableProfile getProfile() {
        return this.entityData.get(DATA_PROFILE);
    }

    public void setProfile(ResolvableProfile profile) {
        this.entityData.set(DATA_PROFILE, profile);
        // 1.21.1 clients cannot resolve a name-only profile themselves (the skin needs its texture properties), so the
        // server resolves it the way 1.21.1 skulls do and syncs the full profile; the stored value stays what was given.
        if (!this.level().isClientSide() && !profile.isResolved()) {
            profile.resolve().thenAcceptAsync(resolved -> {
                if (!this.isRemoved() && this.getProfile() == profile) {
                    this.entityData.set(DATA_PROFILE, resolved);
                }
            }, this.level().getServer() != null ? this.level().getServer() : Runnable::run);
        }
    }

    public boolean getImmovable() {
        return this.entityData.get(DATA_IMMOVABLE);
    }

    public void setImmovable(boolean immovable) {
        this.entityData.set(DATA_IMMOVABLE, immovable);
    }

    @Nullable
    public Component getDescription() {
        return this.entityData.get(DATA_DESCRIPTION).orElse(null);
    }

    public void setDescription(Component description) {
        this.description = description;
        this.updateDescription();
    }

    public void setHideDescription(boolean hide) {
        this.hideDescription = hide;
        this.updateDescription();
    }

    private void updateDescription() {
        this.entityData.set(DATA_DESCRIPTION, this.hideDescription ? Optional.empty() : Optional.of(this.description));
    }

    @Override
    protected boolean isImmobile() {
        return this.getImmovable() || super.isImmobile();
    }

    @Override
    public boolean isEffectiveAi() {
        return !this.getImmovable() && super.isEffectiveAi();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        this.updateSwingTime();
    }

    // ---- equipment (native LivingEntity keeps an EntityEquipment; 1.21.1 leaves storage to subclasses) ----

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return this.armorItems;
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return switch (slot.getType()) {
            case HAND -> this.handItems.get(slot.getIndex());
            case HUMANOID_ARMOR -> this.armorItems.get(slot.getIndex());
            case ANIMAL_ARMOR -> this.bodyItem;
        };
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        this.verifyEquippedItem(stack);
        switch (slot.getType()) {
            case HAND -> this.onEquipItem(slot, this.handItems.set(slot.getIndex(), stack), stack);
            case HUMANOID_ARMOR -> this.onEquipItem(slot, this.armorItems.set(slot.getIndex(), stack), stack);
            case ANIMAL_ARMOR -> {
                ItemStack old = this.bodyItem;
                this.bodyItem = stack;
                this.onEquipItem(slot, old, stack);
            }
        }
    }

    // ---- save data ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        RegistryOps<Tag> ops = this.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        CompoundTag equipment = new CompoundTag();
        for (EquipmentSlot slot : SAVED_SLOTS) {
            ItemStack stack = this.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                equipment.put(slot.getName(), stack.save(this.registryAccess()));
            }
        }
        if (!equipment.isEmpty()) {
            tag.put("equipment", equipment);
        }
        ResolvableProfile.CODEC.encodeStart(ops, this.getProfile()).ifSuccess(t -> tag.put("profile", t));
        LAYERS_CODEC.encodeStart(ops, this.entityData.get(DATA_PLAYER_MODE_CUSTOMISATION)).ifSuccess(t -> tag.put("hidden_layers", t));
        HumanoidArm.CODEC.encodeStart(ops, this.getMainArm()).ifSuccess(t -> tag.put("main_hand", t));
        POSE_CODEC.encodeStart(ops, this.getPose()).ifSuccess(t -> tag.put("pose", t));
        tag.putBoolean("immovable", this.getImmovable());
        Component desc = this.getDescription();
        if (desc != null) {
            if (!desc.equals(DEFAULT_DESCRIPTION)) {
                ComponentSerialization.CODEC.encodeStart(ops, desc).ifSuccess(t -> tag.put("description", t));
            }
        } else {
            tag.putBoolean("hide_description", true);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        RegistryOps<Tag> ops = this.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        if (tag.contains("equipment", Tag.TAG_COMPOUND)) {
            CompoundTag equipment = tag.getCompound("equipment");
            for (EquipmentSlot slot : SAVED_SLOTS) {
                ItemStack stack = equipment.contains(slot.getName(), Tag.TAG_COMPOUND)
                    ? ItemStack.parse(this.registryAccess(), equipment.getCompound(slot.getName())).orElse(ItemStack.EMPTY)
                    : ItemStack.EMPTY;
                this.setItemSlotNoEvent(slot, stack);
            }
        }
        if (tag.contains("profile")) {
            ResolvableProfile.CODEC.parse(ops, tag.get("profile")).ifSuccess(this::setProfile);
        }
        this.entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, tag.contains("hidden_layers")
            ? LAYERS_CODEC.parse(ops, tag.get("hidden_layers")).result().orElse(ALL_LAYERS) : ALL_LAYERS);
        this.setMainArm(tag.contains("main_hand")
            ? HumanoidArm.CODEC.parse(ops, tag.get("main_hand")).result().orElse(DEFAULT_MAIN_HAND) : DEFAULT_MAIN_HAND);
        this.setPose(tag.contains("pose") ? POSE_CODEC.parse(ops, tag.get("pose")).result().orElse(Pose.STANDING) : Pose.STANDING);
        this.setImmovable(tag.getBoolean("immovable"));
        this.setHideDescription(tag.getBoolean("hide_description"));
        this.setDescription(tag.contains("description")
            ? ComponentSerialization.CODEC.parse(ops, tag.get("description")).result().orElse(DEFAULT_DESCRIPTION) : DEFAULT_DESCRIPTION);
    }

    private void setItemSlotNoEvent(EquipmentSlot slot, ItemStack stack) {
        switch (slot.getType()) {
            case HAND -> this.handItems.set(slot.getIndex(), stack);
            case HUMANOID_ARMOR -> this.armorItems.set(slot.getIndex(), stack);
            case ANIMAL_ARMOR -> this.bodyItem = stack;
        }
    }

    /** For tests: the codec used for {@code hidden_layers}. */
    public static Codec<Byte> layersCodec() {
        return LAYERS_CODEC;
    }
}
