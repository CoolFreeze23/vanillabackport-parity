package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.HostileTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-C14: the current game's stare disguise is any head item in {@code #minecraft:gaze_disguise_equipment}
 * (carved pumpkin). NeoForge's hook ({@code isEnderMask} + EnderManAngerEvent) still applies on top.
 */
@Mixin(EnderMan.class)
public abstract class EnderManDisguiseMixin {
    @ModifyExpressionValue(method = "isLookingAtMe", at = @At(value = "INVOKE",
        target = "Lnet/neoforged/neoforge/common/CommonHooks;shouldSuppressEnderManAnger(Lnet/minecraft/world/entity/monster/EnderMan;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean vbp$gazeDisguiseTag(boolean suppressed, @Local ItemStack helmet) {
        return suppressed || ParityConfig.NATIVE_DATAPACK_TAGS.get() && helmet.is(HostileTags.GAZE_DISGUISE_EQUIPMENT);
    }
}
