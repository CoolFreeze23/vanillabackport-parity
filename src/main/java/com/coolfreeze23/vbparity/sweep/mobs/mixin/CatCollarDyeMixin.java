package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.animals.tame.CollarTags;
import com.coolfreeze23.vbparity.sweep.mobs.NativeCollarDye;
import com.coolfreeze23.vbparity.systems.component.mixin.CatInvoker;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native {@code Cat.mobInteract} for the owner of a tamed cat holding an item in {@code #cat_collar_dyes} that is not a
 * DyeItem: a new colour from the item's {@code dye} component dyes the collar (server: one used up, persistent);
 * otherwise the food branch is skipped and the plain interaction / sit toggle runs, as native.
 */
@Mixin(Cat.class)
public abstract class CatCollarDyeMixin extends TamableAnimal {
    protected CatCollarDyeMixin(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void vbp$componentDye(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (!this.isTame() || !this.isOwnedBy(player) || !NativeCollarDye.handles(stack, CollarTags.CAT_COLLAR_DYES)) {
            return;
        }
        Cat self = (Cat) (Object) this;
        DyeColor color = NativeCollarDye.color(stack);
        if (color != null && color != self.getCollarColor()) {
            if (!this.level().isClientSide()) {
                ((CatInvoker) self).vbp$setCollarColor(color);
                stack.consume(1, player);
                this.setPersistenceRequired();
            }
            cir.setReturnValue(InteractionResult.sidedSuccess(this.level().isClientSide()));
            return;
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            this.setOrderedToSit(!this.isOrderedToSit());
            result = InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        cir.setReturnValue(result);
    }
}
