package com.coolfreeze23.vbparity.village;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * PAS-RD-08 / HOS-I11, the one implementation of the native (26.2) ominous banner ({@code Raid.getBannerComponentPatch}):
 * the item name has no colour and the banner is Uncommon (1.21.1: gold name, Common). Switch:
 * {@link ParityConfig#nativeOminousBanner()} (native_ominous_items AND its alias native_ominous_banner).
 * <ul>
 * <li>While on, legacy banners are updated the way native's {@code OminousBannerRarityFix} data fixer does: any white
 * banner whose item name is the ominous banner key gets the plain name and Uncommon, when a stack is decoded (saves,
 * packets, commands) or a banner block entity loads.</li>
 * <li>Both forms count as the ominous banner for captains, banner pickup and the banner goal, whatever the switch says,
 * so worlds keep working both ways. While off, a raider wearing the native form wears the 1.21.1 form after loading
 * (so vanilla's voluntary_exile matches it again).</li>
 * </ul>
 */
public final class OminousBanners {
    public static final String KEY = "block.minecraft.ominous_banner";

    private OminousBanners() {
    }

    public static boolean on() {
        return ParityConfig.nativeOminousBanner();
    }

    public static Component nativeName() {
        return Component.translatable(KEY);
    }

    /** The native form of a 1.21.1-form banner. */
    public static ItemStack toNative(ItemStack banner) {
        ItemStack out = banner.copy();
        out.set(DataComponents.ITEM_NAME, nativeName());
        out.set(DataComponents.RARITY, Rarity.UNCOMMON);
        return out;
    }

    /** The 1.21.1 form of a native-form banner. */
    public static ItemStack toLegacy(ItemStack banner) {
        ItemStack out = banner.copy();
        out.set(DataComponents.ITEM_NAME, Component.translatable(KEY).withStyle(ChatFormatting.GOLD));
        out.set(DataComponents.RARITY, Rarity.COMMON);
        return out;
    }

    private static boolean needsFix(Component name, Rarity rarity) {
        return name != null && name.getContents() instanceof TranslatableContents contents && KEY.equals(contents.getKey())
            && (!name.equals(nativeName()) || rarity != Rarity.UNCOMMON);
    }

    /** Native data fix of a decoded stack, in place (callers check {@link #on()}). */
    public static void fix(ItemStack stack) {
        if (stack.getItem() == Items.WHITE_BANNER && needsFix(stack.get(DataComponents.ITEM_NAME), stack.get(DataComponents.RARITY))) {
            stack.set(DataComponents.ITEM_NAME, nativeName());
            stack.set(DataComponents.RARITY, Rarity.UNCOMMON);
        }
    }

    /** Native data fix of a banner block entity's kept components, or null if nothing changes. */
    public static DataComponentMap fix(DataComponentMap components) {
        if (!needsFix(components.get(DataComponents.ITEM_NAME), components.get(DataComponents.RARITY))) {
            return null;
        }
        return DataComponentMap.builder().addAll(components)
            .set(DataComponents.ITEM_NAME, nativeName())
            .set(DataComponents.RARITY, Rarity.UNCOMMON)
            .build();
    }

    /** True when {@code stack} is the ominous banner in the current form or the other one. */
    public static boolean isOminous(ItemStack stack, HolderGetter<BannerPattern> patterns) {
        ItemStack current = Raid.getLeaderBannerInstance(patterns);
        if (ItemStack.matches(stack, current)) {
            return true;
        }
        ItemStack other = on() ? toLegacy(current) : toNative(current);
        return ItemStack.matches(stack, other);
    }

    /** {@code ItemStack.matches(a, b)}, where b is the current ominous banner: also accepts the other form. */
    public static boolean matchesBanner(ItemStack a, ItemStack b, net.minecraft.core.RegistryAccess registries) {
        if (ItemStack.matches(a, b)) {
            return true;
        }
        HolderGetter<BannerPattern> patterns = registries.lookupOrThrow(Registries.BANNER_PATTERN);
        return ItemStack.matches(b, Raid.getLeaderBannerInstance(patterns)) && isOminous(a, patterns);
    }

    /** On load with the switch off: a raider wearing the native form wears the 1.21.1 one (on: the stack fix did it). */
    public static void migrate(Raider raider) {
        ItemStack head = raider.getItemBySlot(EquipmentSlot.HEAD);
        if (head.isEmpty() || on()) {
            return;
        }
        HolderGetter<BannerPattern> patterns = raider.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN);
        ItemStack current = Raid.getLeaderBannerInstance(patterns);
        if (!ItemStack.matches(head, current) && isOminous(head, patterns)) {
            raider.setItemSlot(EquipmentSlot.HEAD, current.copyWithCount(head.getCount()));
        }
    }
}
