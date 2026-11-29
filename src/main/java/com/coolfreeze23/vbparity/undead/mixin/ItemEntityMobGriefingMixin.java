package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-B15: native ItemEntity.hurtServer returns false when mobGriefing is off and the damage was caused by a mob
 * (creeper and wither explosions, wither skulls). 1.21.1 destroys the item. Every 1.21.1 branch before the health
 * change also returns false without side effects, so answering at the head is the same order.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMobGriefingMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void vbp$mobGriefingOff(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (!self.level().isClientSide && source.getEntity() instanceof Mob
            && !self.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
            && UndeadParity.on(ParityConfig.NATIVE_ITEM_MOB_GRIEFING)) {
            cir.setReturnValue(false);
        }
    }
}
