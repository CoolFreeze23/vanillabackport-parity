package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.NativeUse;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.UseRemainder;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Native {@code Mob.usePlayerItem}: feeding with an item that has {@code use_remainder} leaves the remainder. */
@Mixin(Animal.class)
public abstract class AnimalUseRemainderMixin {
    @WrapMethod(method = "usePlayerItem")
    private void vbp$useRemainder(Player player, InteractionHand hand, ItemStack stack, Operation<Void> original) {
        UseRemainder remainder = NativeComponents.get(stack, NativeComponents.USE_REMAINDER);
        int before = stack.getCount();
        original.call(player, hand, stack);
        if (remainder != null) {
            ItemStack hand2 = remainder.convertIntoRemainder(stack, before, player.hasInfiniteMaterials(), extra -> NativeUse.handleExtra(player, extra));
            player.setItemInHand(hand, hand2);
        }
    }
}
