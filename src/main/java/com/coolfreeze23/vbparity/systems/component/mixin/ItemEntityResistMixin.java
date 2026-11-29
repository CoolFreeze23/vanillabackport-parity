package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.SimpleComponents.DamageResistant;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Native {@code ItemEntity.fireImmune}: {@code !getItem().canBeHurtBy(inFire)}, so damage_resistant to fire counts. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityResistMixin {
    @ModifyReturnValue(method = "fireImmune", at = @At("RETURN"))
    private boolean vbp$damageResistantFire(boolean original) {
        ItemEntity self = (ItemEntity) (Object) this;
        DamageResistant resistant = NativeComponents.get(self.getItem(), NativeComponents.DAMAGE_RESISTANT);
        return original || resistant != null && resistant.isResistantTo(self.damageSources().inFire());
    }
}
