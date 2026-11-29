package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.undead.UndeadParity;
import com.google.common.collect.ImmutableSet;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * HOS-S06: native stray, wither and wither skeleton immunities are block tags (#stray_immune_to = powder snow,
 * #wither_immune_to and #wither_skeleton_immune_to = wither rose); 1.21.1 hard-codes the same blocks. Same contents,
 * so no switch; datapack edits to the tags now apply.
 */
@Mixin(EntityType.class)
public abstract class EntityTypeImmunityMixin {
    @WrapOperation(method = "isBlockDangerous", at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableSet;contains(Ljava/lang/Object;)Z"))
    private boolean vbp$immunityTags(ImmutableSet<?> immuneTo, Object block, Operation<Boolean> original,
                                     @Local(argsOnly = true) BlockState state) {
        EntityType<?> self = (EntityType<?>) (Object) this;
        if (self == EntityType.STRAY) {
            return state.is(UndeadParity.STRAY_IMMUNE_TO);
        } else if (self == EntityType.WITHER) {
            return state.is(UndeadParity.WITHER_IMMUNE_TO);
        } else if (self == EntityType.WITHER_SKELETON) {
            return state.is(UndeadParity.WITHER_SKELETON_IMMUNE_TO);
        }
        return original.call(immuneTo, block);
    }
}
