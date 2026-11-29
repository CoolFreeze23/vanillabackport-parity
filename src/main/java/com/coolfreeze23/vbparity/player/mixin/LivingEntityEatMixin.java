package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The current game's consume flow for foods.
 * <ul>
 *   <li>VP-UI08 (native_consume_game_events): a food with the drink animation (honey) emits drink, not eat.</li>
 *   <li>VP-ME06 (native_food_effect_rolls): a food's effects are one ApplyStatusEffectsConsumeEffect per probability, so
 *   consecutive effects with the same probability are rolled once (golden apple 1 draw instead of 2, enchanted golden
 *   apple 1 instead of 4, pufferfish 1 instead of 3).</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEatMixin {
    @WrapOperation(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;gameEvent(Lnet/minecraft/core/Holder;)V"))
    private void vbp$drinkEvent(LivingEntity self, Holder<GameEvent> event, Operation<Void> original, @Local(argsOnly = true) ItemStack food) {
        if (ParityConfig.NATIVE_CONSUME_GAME_EVENTS.get() && event.is(GameEvent.EAT) && food.getUseAnimation() == UseAnim.DRINK) {
            event = GameEvent.DRINK;
        }
        original.call(self, event);
    }

    @Inject(method = "addEatEffect", at = @At("HEAD"), cancellable = true)
    private void vbp$rollPerGroup(FoodProperties food, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_FOOD_EFFECT_ROLLS.get()) {
            return;
        }
        ci.cancel();
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide) {
            return;
        }
        List<FoodProperties.PossibleEffect> effects = food.effects();
        int i = 0;
        while (i < effects.size()) {
            float probability = effects.get(i).probability();
            int end = i;
            while (end < effects.size() && effects.get(end).probability() == probability) {
                end++;
            }
            if (self.getRandom().nextFloat() < probability) {
                for (int k = i; k < end; k++) {
                    self.addEffect(effects.get(k).effect());
                }
            }
            i = end;
        }
    }
}
