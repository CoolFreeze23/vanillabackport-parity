package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.ConsumableListeners;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native {@code PotionContents.onConsume}: a drunk potion's effects are scaled by its {@code potion_duration_scale}. */
@Mixin(PotionItem.class)
public abstract class PotionItemScaleMixin {
    @WrapOperation(method = "finishUsingItem",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/alchemy/PotionContents;forEachEffect(Ljava/util/function/Consumer;)V"))
    private void vbp$durationScale(PotionContents contents, Consumer<MobEffectInstance> action, Operation<Void> original,
                                   @Local(argsOnly = true) ItemStack stack) {
        float scale = NativeComponents.potionDurationScale(stack);
        if (scale == 1.0F) {
            original.call(contents, action);
        } else {
            original.call(contents, (Consumer<MobEffectInstance>) effect -> action.accept(ConsumableListeners.scaled(effect, scale)));
        }
    }
}
