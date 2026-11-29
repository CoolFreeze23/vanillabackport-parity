package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SignApplicator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native sign dyeing: the dye stack's {@code dye} component gives the text colour. */
@Mixin(SignBlock.class)
public abstract class SignDyeMixin {
    @WrapOperation(method = "useItemOn",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/SignApplicator;tryApplyToSign(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/SignBlockEntity;ZLnet/minecraft/world/entity/player/Player;)Z"))
    private boolean vbp$signDye(SignApplicator applicator, Level level, SignBlockEntity sign, boolean front, Player player,
                                Operation<Boolean> original, @Local(argsOnly = true) ItemStack stack) {
        if (applicator instanceof DyeItem) {
            DyeColor dye = NativeComponents.get(stack, NativeComponents.DYE);
            if (dye != null) {
                return original.call(DyeItem.byColor(dye), level, sign, front, player);
            }
        }
        return original.call(applicator, level, sign, front, player);
    }
}
