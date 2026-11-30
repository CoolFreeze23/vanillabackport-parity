package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.PathBudget;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * RES-ENT-N01: native Mob.onAttributeUpdated re-budgets the path finder when FOLLOW_RANGE changes (finalizeSpawn's
 * bonus, the zombie bonus, loaded or /attribute modifiers): maxVisitedNodes = floor(max(follow range, required) * 16).
 * 1.21.1 keeps the constructor's floor(base * 16) forever. TEMPT_RANGE does not exist on 1.21.1 navigation.
 */
@Mixin(LivingEntity.class)
public abstract class MobPathBudgetMixin {
    @Inject(method = "onAttributeUpdated", at = @At("TAIL"))
    private void vbp$nodeBudget(Holder<Attribute> attribute, CallbackInfo ci) {
        if ((Object) this instanceof Mob mob && attribute.is(Attributes.FOLLOW_RANGE) && PathBudget.on()) {
            PathBudget.update(mob);
        }
    }
}
