package com.coolfreeze23.vbparity.systems.component;

import com.coolfreeze23.vbparity.systems.component.type.BlocksAttacks;
import com.coolfreeze23.vbparity.systems.component.type.Consumable;
import com.coolfreeze23.vbparity.systems.component.type.Equippable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseCooldown;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseRemainder;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.HoneyBottleItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.OminousBottleItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Native 26.2 item use through components: {@code Item.use}, {@code getUseDuration}, {@code getUseAnimation},
 * {@code finishUsingItem}, {@code ItemStack.onUseTick} and {@code applyAfterUseComponentSideEffects}.
 * <p>
 * The consumable / equippable / blocks_attacks paths run for items whose use natively goes through the base {@code Item}
 * methods: items whose 1.21.1 class does not override {@code use}, and the 1.21.1 classes whose behaviour the current
 * game moved into components (potions, milk, honey, ominous bottles, armor, elytra, shields). Items the current game
 * still gives their own use (bows, tridents, buckets, ...) ignore these components there too.
 */
public final class NativeUse {
    private static final Set<Class<?>> COMPONENT_DRIVEN = Set.of(PotionItem.class, MilkBucketItem.class, HoneyBottleItem.class,
        OminousBottleItem.class, ShieldItem.class, ArmorItem.class, ElytraItem.class);
    private static final Map<Class<?>, Boolean> APPLIES = new ConcurrentHashMap<>();

    private NativeUse() {
    }

    /** True when this item's use is the base item use natively. */
    public static boolean appliesTo(Item item) {
        return APPLIES.computeIfAbsent(item.getClass(), NativeUse::computeApplies);
    }

    private static boolean computeApplies(Class<?> cls) {
        try {
            Class<?> declaring = cls.getMethod("use", Level.class, Player.class, InteractionHand.class).getDeclaringClass();
            return declaring == Item.class || COMPONENT_DRIVEN.contains(declaring);
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    @Nullable
    public static Consumable consumable(ItemStack stack) {
        return appliesTo(stack.getItem()) ? NativeComponents.get(stack, NativeComponents.CONSUMABLE) : null;
    }

    @Nullable
    public static BlocksAttacks blocksAttacks(ItemStack stack) {
        return appliesTo(stack.getItem()) ? NativeComponents.get(stack, NativeComponents.BLOCKS_ATTACKS) : null;
    }

    /** Native {@code Item.use}; null when the native code would fall through to the 1.21.1 item's own use. */
    @Nullable
    public static InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (!appliesTo(stack.getItem()) || !NativeComponents.on()) {
            return null;
        }
        Consumable consumable = NativeComponents.get(stack, NativeComponents.CONSUMABLE);
        if (consumable != null) {
            if (!consumable.canConsume(player, stack)) {
                return InteractionResultHolder.fail(stack);
            }
            if (consumable.consumeTicks() > 0) {
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
            ItemStack result = consumable.onConsume(level, player, stack);
            return InteractionResultHolder.consume(result);
        }
        Equippable equippable = NativeComponents.get(stack, NativeComponents.EQUIPPABLE);
        if (equippable != null && equippable.swappable()) {
            InteractionResultHolder<ItemStack> swap = equippable.swapWithEquipmentSlot(stack, player);
            return swap != null ? swap : InteractionResultHolder.pass(stack);
        }
        if (NativeComponents.get(stack, NativeComponents.BLOCKS_ATTACKS) != null) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return null;
    }

    /** Native {@code ItemStack.applyAfterUseComponentSideEffects}. */
    public static ItemStack applyAfterUse(ItemStack result, LivingEntity user, ItemStack before) {
        if (!NativeComponents.on()) {
            return result;
        }
        UseRemainder remainder = useRemainder(before);
        UseCooldown cooldown = NativeComponents.get(before, NativeComponents.USE_COOLDOWN);
        ItemStack out = result;
        if (remainder != null) {
            out = remainder.convertIntoRemainder(result, before.getCount(), user.hasInfiniteMaterials(), extra -> handleExtra(user, extra));
        }
        if (cooldown != null) {
            cooldown.apply(before, user);
        }
        return out;
    }

    /**
     * The stack's {@code use_remainder}. When the stack is consumed through a native consumable, items whose 1.21.1 class
     * returned the container themselves get the current game's default remainder instead.
     */
    @Nullable
    public static UseRemainder useRemainder(ItemStack before) {
        UseRemainder explicit = NativeComponents.get(before, NativeComponents.USE_REMAINDER);
        if (explicit != null || consumable(before) == null) {
            return explicit;
        }
        Item item = before.getItem();
        Item container = null;
        if (item == Items.POTION || item == Items.HONEY_BOTTLE) {
            container = Items.GLASS_BOTTLE;
        } else if (item == Items.MILK_BUCKET) {
            container = Items.BUCKET;
        } else if (item == Items.MUSHROOM_STEW || item == Items.RABBIT_STEW || item == Items.BEETROOT_SOUP || item == Items.SUSPICIOUS_STEW) {
            container = Items.BOWL;
        }
        return container != null ? new UseRemainder(new ItemStack(container)) : null;
    }

    /** Native {@code handleExtraItemsCreatedOnUse}: only server players keep the extra items. */
    public static void handleExtra(LivingEntity user, ItemStack extra) {
        if (user instanceof ServerPlayer player && !player.getInventory().add(extra)) {
            player.drop(extra, false);
        }
    }
}
