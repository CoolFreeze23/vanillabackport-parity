package com.coolfreeze23.vbparity.systems.component.type;

import com.coolfreeze23.vbparity.systems.component.NativeCodecs;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.jetbrains.annotations.Nullable;

/** Native 26.2 {@code minecraft:equippable}. The native {@code saddle} slot has no 1.21.1 equipment slot; see {@link Slot}. */
public record Equippable(
    Slot slot,
    Holder<SoundEvent> equipSound,
    Optional<ResourceLocation> assetId,
    Optional<ResourceLocation> cameraOverlay,
    Optional<HolderSet<EntityType<?>>> allowedEntities,
    boolean dispensable,
    boolean swappable,
    boolean damageOnHurt,
    boolean equipOnInteract,
    boolean canBeSheared,
    Holder<SoundEvent> shearingSound
) {
    public static final Codec<Equippable> CODEC = RecordCodecBuilder.create(i -> i.group(
            Slot.CODEC.fieldOf("slot").forGetter(Equippable::slot),
            SoundEvent.CODEC.optionalFieldOf("equip_sound", SoundEvents.ARMOR_EQUIP_GENERIC).forGetter(Equippable::equipSound),
            ResourceLocation.CODEC.optionalFieldOf("asset_id").forGetter(Equippable::assetId),
            ResourceLocation.CODEC.optionalFieldOf("camera_overlay").forGetter(Equippable::cameraOverlay),
            RegistryCodecs.homogeneousList(Registries.ENTITY_TYPE).optionalFieldOf("allowed_entities").forGetter(Equippable::allowedEntities),
            Codec.BOOL.optionalFieldOf("dispensable", true).forGetter(Equippable::dispensable),
            Codec.BOOL.optionalFieldOf("swappable", true).forGetter(Equippable::swappable),
            Codec.BOOL.optionalFieldOf("damage_on_hurt", true).forGetter(Equippable::damageOnHurt),
            Codec.BOOL.optionalFieldOf("equip_on_interact", false).forGetter(Equippable::equipOnInteract),
            Codec.BOOL.optionalFieldOf("can_be_sheared", false).forGetter(Equippable::canBeSheared),
            SoundEvent.CODEC.optionalFieldOf("shearing_sound", NativeCodecs.sound("item.shears.snip")).forGetter(Equippable::shearingSound))
        .apply(i, Equippable::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Equippable> STREAM_CODEC = StreamCodec.of(Equippable::write, Equippable::read);

    private static void write(RegistryFriendlyByteBuf buf, Equippable e) {
        Slot.STREAM_CODEC.encode(buf, e.slot);
        SoundEvent.STREAM_CODEC.encode(buf, e.equipSound);
        ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional).encode(buf, e.assetId);
        ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional).encode(buf, e.cameraOverlay);
        ByteBufCodecs.holderSet(Registries.ENTITY_TYPE).apply(ByteBufCodecs::optional).encode(buf, e.allowedEntities);
        buf.writeBoolean(e.dispensable);
        buf.writeBoolean(e.swappable);
        buf.writeBoolean(e.damageOnHurt);
        buf.writeBoolean(e.equipOnInteract);
        buf.writeBoolean(e.canBeSheared);
        SoundEvent.STREAM_CODEC.encode(buf, e.shearingSound);
    }

    private static Equippable read(RegistryFriendlyByteBuf buf) {
        return new Equippable(
            Slot.STREAM_CODEC.decode(buf),
            SoundEvent.STREAM_CODEC.decode(buf),
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional).decode(buf),
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional).decode(buf),
            ByteBufCodecs.holderSet(Registries.ENTITY_TYPE).apply(ByteBufCodecs::optional).decode(buf),
            buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(),
            SoundEvent.STREAM_CODEC.decode(buf));
    }

    /** The 1.21.1 slot, or null for the native saddle slot. */
    @Nullable
    public EquipmentSlot equipmentSlot() {
        return this.slot.slot;
    }

    public boolean canBeEquippedBy(EntityType<?> type) {
        return this.allowedEntities.isEmpty() || this.allowedEntities.get().contains(type.builtInRegistryHolder());
    }

    /** Native {@code swapWithEquipmentSlot}. Returns null for PASS. */
    @Nullable
    public InteractionResultHolder<ItemStack> swapWithEquipmentSlot(ItemStack inHand, Player player) {
        EquipmentSlot target = this.equipmentSlot();
        if (target == null || !player.canUseSlot(target) || !this.canBeEquippedBy(player.getType())) {
            return null;
        }
        ItemStack inSlot = player.getItemBySlot(target);
        if ((EnchantmentHelper.has(inSlot, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE) && !player.isCreative())
            || ItemStack.isSameItemSameComponents(inHand, inSlot)) {
            return InteractionResultHolder.fail(inHand);
        }
        if (!player.level().isClientSide()) {
            player.awardStat(Stats.ITEM_USED.get(inHand.getItem()));
        }
        if (inHand.getCount() <= 1) {
            ItemStack toHand = inSlot.isEmpty() ? inHand : inSlot.copyAndClear();
            ItemStack toSlot = player.isCreative() ? inHand.copy() : inHand.copyAndClear();
            player.setItemSlot(target, toSlot);
            return InteractionResultHolder.sidedSuccess(toHand, player.level().isClientSide());
        }
        ItemStack toInventory = inSlot.copyAndClear();
        ItemStack toSlot = inHand.consumeAndReturn(1, player);
        player.setItemSlot(target, toSlot);
        if (!player.getInventory().add(toInventory)) {
            player.drop(toInventory, false);
        }
        return InteractionResultHolder.sidedSuccess(inHand, player.level().isClientSide());
    }

    public static Builder builder(Slot slot) {
        return new Builder(slot);
    }

    /** Native {@code Equippable.Builder}. */
    public static final class Builder {
        private final Slot slot;
        private Holder<SoundEvent> equipSound = SoundEvents.ARMOR_EQUIP_GENERIC;
        private Optional<ResourceLocation> assetId = Optional.empty();
        private Optional<ResourceLocation> cameraOverlay = Optional.empty();
        private Optional<HolderSet<EntityType<?>>> allowedEntities = Optional.empty();
        private boolean dispensable = true;
        private boolean swappable = true;
        private boolean damageOnHurt = true;
        private boolean equipOnInteract;
        private boolean canBeSheared;
        private Holder<SoundEvent> shearingSound = NativeCodecs.sound("item.shears.snip");

        private Builder(Slot slot) {
            this.slot = slot;
        }

        public Builder sound(Holder<SoundEvent> sound) {
            this.equipSound = sound;
            return this;
        }

        public Builder asset(ResourceLocation asset) {
            this.assetId = Optional.of(asset);
            return this;
        }

        public Builder overlay(ResourceLocation overlay) {
            this.cameraOverlay = Optional.of(overlay);
            return this;
        }

        public Builder allowed(HolderSet<EntityType<?>> allowed) {
            this.allowedEntities = Optional.of(allowed);
            return this;
        }

        public Builder swappable(boolean swappable) {
            this.swappable = swappable;
            return this;
        }

        public Builder damageOnHurt(boolean damageOnHurt) {
            this.damageOnHurt = damageOnHurt;
            return this;
        }

        public Builder equipOnInteract(boolean equipOnInteract) {
            this.equipOnInteract = equipOnInteract;
            return this;
        }

        public Builder sheared(boolean sheared) {
            this.canBeSheared = sheared;
            return this;
        }

        public Builder shearSound(Holder<SoundEvent> sound) {
            this.shearingSound = sound;
            return this;
        }

        public Equippable build() {
            return new Equippable(this.slot, this.equipSound, this.assetId, this.cameraOverlay, this.allowedEntities, this.dispensable,
                this.swappable, this.damageOnHurt, this.equipOnInteract, this.canBeSheared, this.shearingSound);
        }
    }

    /** Native equipment slots, with native ids and names. */
    public enum Slot implements StringRepresentable {
        MAINHAND(0, "mainhand", EquipmentSlot.MAINHAND),
        FEET(1, "feet", EquipmentSlot.FEET),
        LEGS(2, "legs", EquipmentSlot.LEGS),
        CHEST(3, "chest", EquipmentSlot.CHEST),
        HEAD(4, "head", EquipmentSlot.HEAD),
        OFFHAND(5, "offhand", EquipmentSlot.OFFHAND),
        BODY(6, "body", EquipmentSlot.BODY),
        SADDLE(7, "saddle", null);

        public static final Codec<Slot> CODEC = StringRepresentable.fromEnum(Slot::values);
        private static final IntFunction<Slot> BY_ID = ByIdMap.continuous(s -> s.id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
        public static final StreamCodec<ByteBuf, Slot> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, s -> s.id);
        private final int id;
        private final String name;
        @Nullable
        private final EquipmentSlot slot;

        Slot(int id, String name, @Nullable EquipmentSlot slot) {
            this.id = id;
            this.name = name;
            this.slot = slot;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        public static Slot of(EquipmentSlot slot) {
            for (Slot s : values()) {
                if (s.slot == slot) {
                    return s;
                }
            }
            return MAINHAND;
        }
    }
}
