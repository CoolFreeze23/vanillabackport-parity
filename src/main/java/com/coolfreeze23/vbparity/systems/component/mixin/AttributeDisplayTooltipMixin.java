package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.AttributeDisplay;
import com.coolfreeze23.vbparity.systems.component.ComponentExtras;
import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.util.AttributeUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native attribute modifier {@code display} in tooltips (NeoForge builds them in {@code AttributeUtil}): {@code hidden}
 * modifiers get no line, and {@code override} replaces the modifier's line with its text.
 */
@Mixin(AttributeUtil.class)
public abstract class AttributeDisplayTooltipMixin {
    @ModifyReturnValue(method = "getSortedModifiers", at = @At("RETURN"))
    private static Multimap<Holder<Attribute>, AttributeModifier> vbp$dropHidden(Multimap<Holder<Attribute>, AttributeModifier> map,
                                                                                ItemStack stack, EquipmentSlotGroup slot) {
        if (NativeComponents.on()) {
            map.entries().removeIf(e -> ComponentExtras.display(e.getValue()).type() == AttributeDisplay.Type.HIDDEN);
        }
        return map;
    }

    @WrapOperation(method = {"applyTextFor", "lambda$applyTextFor$3"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/attributes/Attribute;toComponent(Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;Lnet/minecraft/world/item/TooltipFlag;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent vbp$overrideText(Attribute attribute, AttributeModifier modifier, TooltipFlag flag,
                                                     Operation<MutableComponent> original) {
        AttributeDisplay display = ComponentExtras.displayOrNull(modifier);
        if (display != null && display.type() == AttributeDisplay.Type.OVERRIDE && NativeComponents.on()) {
            return display.text().map(c -> c.copy()).orElseGet(() -> original.call(attribute, modifier, flag));
        }
        return original.call(attribute, modifier, flag);
    }
}
