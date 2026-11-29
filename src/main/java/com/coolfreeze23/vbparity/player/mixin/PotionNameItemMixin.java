package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PotionNames;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TippedArrowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** VP-ME07: a potion or tipped arrow with potion_contents.custom_name is named "<item>.effect.<custom_name>", as natively. */
@Mixin({PotionItem.class, TippedArrowItem.class})
public abstract class PotionNameItemMixin {
    @Inject(method = "getDescriptionId(Lnet/minecraft/world/item/ItemStack;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void vbp$customName(ItemStack stack, CallbackInfoReturnable<String> cir) {
        String name = PotionNames.name(stack);
        if (name != null) {
            cir.setReturnValue(((Item) (Object) this).getDescriptionId() + ".effect." + name);
        }
    }
}
