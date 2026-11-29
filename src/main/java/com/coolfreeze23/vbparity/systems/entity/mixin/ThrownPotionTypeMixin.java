package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.systems.entity.NativeEntityTypes;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-30: native ThrownSplashPotion / ThrownLingeringPotion decide splash or lingering by their type, not by the item, and
 * the lingering one's default item is the lingering potion.
 */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionTypeMixin {
    @ModifyReturnValue(method = "isLingering", at = @At("RETURN"))
    private boolean vbp$lingeringByType(boolean original) {
        ThrownPotion self = (ThrownPotion) (Object) this;
        if (NativeEntityTypes.isLingering(self.getType())) {
            return true;
        }
        if (NativeEntityTypes.isSplash(self.getType())) {
            return false;
        }
        return original;
    }

    @ModifyReturnValue(method = "getDefaultItem", at = @At("RETURN"))
    private Item vbp$defaultItem(Item original) {
        return NativeEntityTypes.isLingering(((ThrownPotion) (Object) this).getType()) ? Items.LINGERING_POTION : original;
    }
}
