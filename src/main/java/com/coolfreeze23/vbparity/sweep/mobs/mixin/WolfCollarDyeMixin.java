package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.animals.tame.CollarTags;
import com.coolfreeze23.vbparity.sweep.mobs.NativeCollarDye;
import com.coolfreeze23.vbparity.systems.component.mixin.WolfInvoker;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native {@code Wolf.mobInteract} for a tamed wolf and an item in {@code #wolf_collar_dyes} that is not a DyeItem: the
 * owner dyes the collar with the item's {@code dye} component (one used up), otherwise the plain mob interaction runs
 * (no armour, repair or sit branch), as native.
 */
@Mixin(Wolf.class)
public abstract class WolfCollarDyeMixin extends TamableAnimal {
    protected WolfCollarDyeMixin(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void vbp$componentDye(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.level().isClientSide || !this.isTame() || this.isFood(stack) && this.getHealth() < this.getMaxHealth()
            || !this.isOwnedBy(player) || !NativeCollarDye.handles(stack, CollarTags.WOLF_COLLAR_DYES)) {
            return;
        }
        Wolf self = (Wolf) (Object) this;
        DyeColor color = NativeCollarDye.color(stack);
        if (color != null && color != self.getCollarColor()) {
            ((WolfInvoker) self).vbp$setCollarColor(color);
            stack.consume(1, player);
            cir.setReturnValue(InteractionResult.SUCCESS);
            return;
        }
        cir.setReturnValue(super.mobInteract(player, hand));
    }
}
