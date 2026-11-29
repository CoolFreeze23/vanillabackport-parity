package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.NativeUse;
import com.coolfreeze23.vbparity.systems.component.type.Consumable;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 component-driven item use (consumable, equippable, blocks_attacks) and the after-use side effects
 * (use_remainder, use_cooldown) at the {@code ItemStack} level, as native {@code ItemStack} and base {@code Item} do.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackUseMixin {
    @WrapMethod(method = "use")
    private InteractionResultHolder<ItemStack> vbp$nativeUse(Level level, Player player, InteractionHand hand,
                                                            Operation<InteractionResultHolder<ItemStack>> original) {
        ItemStack self = (ItemStack) (Object) this;
        if (!NativeComponents.on()) {
            return original.call(level, player, hand);
        }
        ItemStack before = self.copy();
        boolean instant = self.getUseDuration(player) <= 0;
        InteractionResultHolder<ItemStack> result = NativeUse.use(level, player, hand, self);
        if (result == null) {
            result = original.call(level, player, hand);
        }
        if (instant && result.getResult().consumesAction()) {
            ItemStack after = NativeUse.applyAfterUse(result.getObject(), player, before);
            if (after != result.getObject()) {
                return new InteractionResultHolder<>(result.getResult(), after);
            }
        }
        return result;
    }

    @WrapMethod(method = "finishUsingItem")
    private ItemStack vbp$nativeFinish(Level level, LivingEntity entity, Operation<ItemStack> original) {
        ItemStack self = (ItemStack) (Object) this;
        if (!NativeComponents.on()) {
            return original.call(level, entity);
        }
        ItemStack before = self.copy();
        Consumable consumable = NativeUse.consumable(self);
        ItemStack result = consumable != null ? consumable.onConsume(level, entity, self) : original.call(level, entity);
        return NativeUse.applyAfterUse(result, entity, before);
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeUseDuration(LivingEntity user, CallbackInfoReturnable<Integer> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Consumable consumable = NativeUse.consumable(self);
        if (consumable != null) {
            cir.setReturnValue(consumable.consumeTicks());
        } else if (NativeUse.blocksAttacks(self) != null) {
            cir.setReturnValue(72000);
        }
    }

    @Inject(method = "getUseAnimation", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeUseAnimation(CallbackInfoReturnable<UseAnim> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Consumable consumable = NativeUse.consumable(self);
        if (consumable != null) {
            cir.setReturnValue(consumable.animation().toUseAnim());
        } else if (NativeUse.blocksAttacks(self) != null) {
            cir.setReturnValue(UseAnim.BLOCK);
        }
    }

    @Inject(method = "onUseTick", at = @At("HEAD"))
    private void vbp$consumableTick(Level level, LivingEntity entity, int ticksRemaining, CallbackInfo ci) {
        ItemStack self = (ItemStack) (Object) this;
        Consumable consumable = NativeUse.consumable(self);
        if (consumable != null && consumable.shouldEmitParticlesAndSounds(ticksRemaining)) {
            consumable.emitParticlesAndSounds(entity.getRandom(), entity, self, 5);
        }
    }
}
