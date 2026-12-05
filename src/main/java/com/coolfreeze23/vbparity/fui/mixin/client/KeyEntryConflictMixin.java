package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.FuiSwitches;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsList;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * FIN-CLIENTUI-07: native KeyBindsList.KeyEntry marks a conflict in yellow (stripe -256, "[ key ]" text) instead of red,
 * and does not count two keys that only collide while both are still on their defaults
 * ({@code otherKey != key && key.same(otherKey) && (!otherKey.isDefault() || !key.isDefault())}). NeoForge's modifier
 * conflict term follows the same default rule.
 */
@Mixin(KeyBindsList.KeyEntry.class)
public abstract class KeyEntryConflictMixin {
    @ModifyConstant(method = "render", constant = @Constant(intValue = -65536))
    private int vbp$yellowStripe(int red) {
        return FuiSwitches.screens() ? -256 : red;
    }

    @ModifyExpressionValue(method = "refreshEntry",
        at = @At(value = "FIELD", target = "Lnet/minecraft/ChatFormatting;RED:Lnet/minecraft/ChatFormatting;", opcode = Opcodes.GETSTATIC))
    private ChatFormatting vbp$yellowText(ChatFormatting red) {
        return FuiSwitches.screens() ? ChatFormatting.YELLOW : red;
    }

    @WrapOperation(method = "refreshEntry",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;same(Lnet/minecraft/client/KeyMapping;)Z"))
    private boolean vbp$sameNotBothDefault(KeyMapping key, KeyMapping other, Operation<Boolean> original) {
        boolean same = original.call(key, other);
        return FuiSwitches.screens() ? same && (!other.isDefault() || !key.isDefault()) : same;
    }

    @WrapOperation(method = "refreshEntry",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;hasKeyModifierConflict(Lnet/minecraft/client/KeyMapping;)Z"))
    private boolean vbp$modifierNotBothDefault(KeyMapping other, KeyMapping key, Operation<Boolean> original) {
        boolean conflict = original.call(other, key);
        return FuiSwitches.screens() ? conflict && other != key && (!other.isDefault() || !key.isDefault()) : conflict;
    }
}
