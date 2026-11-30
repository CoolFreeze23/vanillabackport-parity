package com.coolfreeze23.vbparity.sweep.sys;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Native {@code Entity.applyComponentsFromItemStack} parts the 1.21.1 item paths miss: {@code custom_data} becomes the
 * entity's {@code data} compound, and (for spawn-egg babies) the variant components and the custom name apply before the
 * baby is added.
 */
public final class ItemSpawnComponents {
    private ItemSpawnComponents() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_ITEM_SPAWN_COMPONENTS);
    }

    /** Native Entity.applyImplicitComponent(CUSTOM_DATA). */
    public static void applyCustomData(Entity entity, ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && ParityConfig.on(ParityConfig.NATIVE_NBT_KEYS)) {
            ((EntityCustomData) entity).vbp$setCustomData(data.copyTag());
        }
    }

    /** Native applyComponentsFromItemStack: variant components, custom name, custom data. */
    public static void applyAll(Entity entity, ItemStack stack) {
        if (NativeComponents.on()) {
            VariantComponents.applyAll(entity, stack);
        }
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            entity.setCustomName(stack.get(DataComponents.CUSTOM_NAME));
        }
        applyCustomData(entity, stack);
    }
}
