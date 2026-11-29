package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.village.VillageData;
import java.util.function.Consumer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * PAS-VB-12: native {@code EntityType.appendDefaultStackConfig} applies the stack's components to the spawned entity
 * before its entity data; for villagers and zombie villagers that is {@code villager/variant}.
 */
@Mixin(EntityType.class)
public abstract class EntityTypeVariantMixin {
    @ModifyArg(method = "appendDefaultStackConfig", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/EntityType;appendCustomEntityStackConfig(Ljava/util/function/Consumer;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Ljava/util/function/Consumer;"),
        index = 0)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Consumer vbp$variantComponent(Consumer consumer, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) ItemStack stack) {
        return VillageData.appendVariantConfig((Consumer<net.minecraft.world.entity.Entity>) consumer, stack);
    }
}
