package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.NativeWeapon;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DamageResistant;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Enchantable;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.Weapon;
import com.coolfreeze23.vbparity.systems.component.type.TooltipDisplay;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.common.util.AttributeTooltipContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 stack-level components: damage_resistant ({@code canBeHurtBy}), enchantable ({@code isEnchantable}),
 * weapon ({@code hurtEnemy}/{@code postHurtEnemy}) and tooltip_display (whole tooltip and per-component lines).
 */
@Mixin(ItemStack.class)
public abstract class ItemStackComponentsMixin {
    @ModifyReturnValue(method = "canBeHurtBy", at = @At("RETURN"))
    private boolean vbp$damageResistant(boolean original, DamageSource source) {
        DamageResistant resistant = NativeComponents.get((ItemStack) (Object) this, NativeComponents.DAMAGE_RESISTANT);
        return original && (resistant == null || !resistant.isResistantTo(source));
    }

    @Inject(method = "isEnchantable", at = @At("HEAD"), cancellable = true)
    private void vbp$enchantable(CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Enchantable enchantable = NativeComponents.get(self, NativeComponents.ENCHANTABLE);
        if (enchantable != null) {
            ItemEnchantments enchantments = self.get(DataComponents.ENCHANTMENTS);
            cir.setReturnValue(enchantments != null && enchantments.isEmpty());
        }
    }

    /** Native {@code hurtEnemy}: an item with {@code weapon} counts as used for the attack. */
    @ModifyReturnValue(method = "hurtEnemy", at = @At("RETURN"))
    private boolean vbp$weaponUsed(boolean original, LivingEntity target, Player attacker) {
        ItemStack self = (ItemStack) (Object) this;
        if (!original && NativeComponents.get(self, NativeComponents.WEAPON) != null) {
            attacker.awardStat(Stats.ITEM_USED.get(self.getItem()));
            return true;
        }
        return original;
    }

    /**
     * Native {@code postHurtEnemy}: {@code weapon} costs {@code item_damage_per_attack}. 1.21.1 items that damage
     * themselves in {@code postHurtEnemy} are adjusted in WeaponDamageMixin; other items take the damage here.
     */
    @Inject(method = "postHurtEnemy", at = @At("TAIL"))
    private void vbp$weaponDamage(LivingEntity target, Player attacker, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        Weapon weapon = NativeComponents.get(self, NativeComponents.WEAPON);
        if (weapon != null && !NativeWeapon.selfDamaging(self.getItem())) {
            self.hurtAndBreak(weapon.itemDamagePerAttack(), attacker, EquipmentSlot.MAINHAND);
        }
    }

    @WrapOperation(method = "getTooltipLines",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;has(Lnet/minecraft/core/component/DataComponentType;)Z"))
    private boolean vbp$hideTooltip(ItemStack self, DataComponentType<?> type, Operation<Boolean> original) {
        if (type == DataComponents.HIDE_TOOLTIP) {
            TooltipDisplay display = NativeComponents.get(self, NativeComponents.TOOLTIP_DISPLAY);
            if (display != null && display.hideTooltip()) {
                return true;
            }
        }
        return original.call(self, type);
    }

    @Inject(method = "addToTooltip", at = @At("HEAD"), cancellable = true)
    private <T> void vbp$hiddenComponent(DataComponentType<T> type, Item.TooltipContext context, Consumer<Component> consumer,
                                         TooltipFlag flag, CallbackInfo ci) {
        TooltipDisplay display = NativeComponents.get((ItemStack) (Object) this, NativeComponents.TOOLTIP_DISPLAY);
        if (display != null && !display.shows(type)) {
            ci.cancel();
        }
    }

    @WrapOperation(method = "getTooltipLines",
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/util/AttributeUtil;addAttributeTooltips(Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;Lnet/neoforged/neoforge/common/util/AttributeTooltipContext;)V"))
    private void vbp$hiddenAttributes(ItemStack self, Consumer<Component> consumer, AttributeTooltipContext ctx, Operation<Void> original) {
        TooltipDisplay display = NativeComponents.get(self, NativeComponents.TOOLTIP_DISPLAY);
        if (display == null || display.shows(DataComponents.ATTRIBUTE_MODIFIERS)) {
            original.call(self, consumer, ctx);
        }
    }

    /** Native {@code SulfurCubeContent.addToTooltip}, after the lore and before the attribute lines. */
    @Inject(method = "getTooltipLines",
        at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/common/util/AttributeUtil;addAttributeTooltips(Lnet/minecraft/world/item/ItemStack;Ljava/util/function/Consumer;Lnet/neoforged/neoforge/common/util/AttributeTooltipContext;)V"))
    private void vbp$sulfurCubeContentTooltip(Item.TooltipContext context, Player player, TooltipFlag flag,
                                              CallbackInfoReturnable<java.util.List<Component>> cir,
                                              @com.llamalad7.mixinextras.sugar.Local Consumer<Component> consumer) {
        ItemStack self = (ItemStack) (Object) this;
        var content = NativeComponents.get(self, NativeComponents.SULFUR_CUBE_CONTENT);
        TooltipDisplay display = NativeComponents.get(self, NativeComponents.TOOLTIP_DISPLAY);
        if (content != null && (display == null || display.shows(NativeComponents.SULFUR_CUBE_CONTENT))) {
            consumer.accept(Component.translatable("entity.minecraft.sulfur_cube.content", content.absorbedBlockItemStack().getHoverName())
                .withStyle(net.minecraft.ChatFormatting.ITALIC, net.minecraft.ChatFormatting.GRAY));
        }
    }

    @WrapOperation(method = "getTooltipLines",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/AdventureModePredicate;showInTooltip()Z", ordinal = 0))
    private boolean vbp$hiddenCanBreak(AdventureModePredicate predicate, Operation<Boolean> original) {
        TooltipDisplay display = NativeComponents.get((ItemStack) (Object) this, NativeComponents.TOOLTIP_DISPLAY);
        return original.call(predicate) && (display == null || display.shows(DataComponents.CAN_BREAK));
    }

    @WrapOperation(method = "getTooltipLines",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/AdventureModePredicate;showInTooltip()Z", ordinal = 1))
    private boolean vbp$hiddenCanPlaceOn(AdventureModePredicate predicate, Operation<Boolean> original) {
        TooltipDisplay display = NativeComponents.get((ItemStack) (Object) this, NativeComponents.TOOLTIP_DISPLAY);
        return original.call(predicate) && (display == null || display.shows(DataComponents.CAN_PLACE_ON));
    }
}
