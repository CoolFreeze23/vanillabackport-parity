package com.coolfreeze23.vbparity.wild.mixin;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * WILD-12 / WILD-13 save migration: every saved stack is read through ItemStack.CODEC or SINGLE_ITEM_CODEC (the strict
 * and optional codecs are built from them), so wrapping both turns the previous version's custom-model-data maps into the
 * native map items wherever they are stored: chests, inventories, item frames, bundles, shulker boxes, entities.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMapMigrationMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @ModifyExpressionValue(
        method = "<clinit>",
        at = {
            @At(value = "INVOKE", target = "Lcom/mojang/serialization/Codec;lazyInitialized(Ljava/util/function/Supplier;)Lcom/mojang/serialization/Codec;", ordinal = 0, remap = false),
            @At(value = "INVOKE", target = "Lcom/mojang/serialization/Codec;lazyInitialized(Ljava/util/function/Supplier;)Lcom/mojang/serialization/Codec;", ordinal = 1, remap = false)
        }
    )
    private static Codec vbp$migrateLegacyMaps(Codec codec) {
        return ((Codec<ItemStack>) codec).xmap(NativeMaps::migrate, stack -> stack);
    }
}
