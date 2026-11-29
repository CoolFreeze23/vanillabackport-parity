package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.MaceItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-M04: native MaceItem.knockbackPredicate also spares entities allied either way with the attacker (native
 * isAlliedTo is symmetric, so teammates' pets too), pets owned by the hit entity, and creative-flying players.
 */
@Mixin(MaceItem.class)
public abstract class MaceKnockbackPredicateMixin {
    @ModifyReturnValue(method = "knockbackPredicate", at = @At("RETURN"))
    private static Predicate<LivingEntity> vbp$nativeExclusions(Predicate<LivingEntity> original,
                                                                 @Local(argsOnly = true) Player player, @Local(argsOnly = true) Entity entity) {
        if (!UndeadParity.on(ParityConfig.NATIVE_MACE_KNOCKBACK_PREDICATE)) {
            return original;
        }
        return original.and(UndeadParity.nativeKnockbackExtras(player, entity));
    }
}
