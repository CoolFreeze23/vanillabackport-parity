package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.animals.bee.FollowRanges;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PAS-DS-02 / PAS-VB-05: native path range is {@code max(FOLLOW_RANGE, requiredPathLength)}; the one createPath hook,
 * for bees, allays, llamas and villagers ({@link FollowRanges#requiredPathLength}).
 */
@Mixin(PathNavigation.class)
public abstract class PathNavigationRequiredLengthMixin {
    @Shadow
    @Final
    protected Mob mob;

    @ModifyExpressionValue(
        method = "createPath(Ljava/util/Set;IZI)Lnet/minecraft/world/level/pathfinder/Path;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Mob;getAttributeValue(Lnet/minecraft/core/Holder;)D")
    )
    private double vbp$requiredPathLength(double followRange) {
        // RES-ENT-N02: native requiredPathLength defaults to 16 for every navigation (native_path_budget)
        float required = com.coolfreeze23.vbparity.rentity.PathBudget.on()
            ? com.coolfreeze23.vbparity.rentity.PathBudget.requiredPathLength(this.mob) : FollowRanges.requiredPathLength(this.mob);
        return Math.max(followRange, required);
    }
}
