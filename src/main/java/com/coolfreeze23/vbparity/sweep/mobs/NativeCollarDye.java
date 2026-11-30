package com.coolfreeze23.vbparity.sweep.mobs;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Native wolf and cat collar dyeing (26.2 {@code Wolf/Cat.mobInteract}): an item in {@code #wolf_collar_dyes} /
 * {@code #cat_collar_dyes} dyes the collar with its {@code dye} component, whatever its item class. 1.21.1 only lets
 * {@code DyeItem}s in (the DyeItem path itself is the animals tag check plus the component port's colour hook), so this
 * handles the tagged items that are not DyeItems.
 */
public final class NativeCollarDye {
    private NativeCollarDye() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_COLLAR_DYE_COMPONENT) && ParityConfig.on(ParityConfig.NATIVE_MOB_DATA)
            && NativeComponents.on() && NativeComponents.active(NativeComponents.DYE) != null;
    }

    /** True for a tagged item that 1.21.1 would not treat as a dye. */
    public static boolean handles(ItemStack stack, net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tag) {
        return on() && !(stack.getItem() instanceof DyeItem) && stack.is(tag);
    }

    @Nullable
    public static DyeColor color(ItemStack stack) {
        return NativeComponents.get(stack, NativeComponents.DYE);
    }
}
