package com.coolfreeze23.vbparity.rentity;

import com.coolfreeze23.vbparity.animals.bee.FollowRanges;
import com.coolfreeze23.vbparity.garden.mixin.PathFinderAccessor;
import com.coolfreeze23.vbparity.garden.mixin.PathNavigationAccessor;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;

/**
 * RES-ENT-N01 / N02: native PathNavigation.requiredPathLength (default 16; 48 for bees, allays, villagers, the copper
 * golem and the ghastling; 40 for llamas) and updatePathfinderMaxVisitedNodes.
 */
public final class PathBudget {
    private static final String COPPER_GOLEM_NAVIGATION = "com.blackgear.vanillabackport.common.level.entities.mob.animal.golem.copper_golem.CopperGolemPathNavigation";
    private static final String GHASTLING_NAVIGATION = "com.blackgear.vanillabackport.common.level.entities.mob.animal.happy_ghast.HappyGhast$BabyFlyingPathNavigation";

    private PathBudget() {
    }

    public static boolean on() {
        return REntity.on(ParityConfig.NATIVE_PATH_BUDGET);
    }

    /** Native requiredPathLength of this mob's navigation. */
    public static float requiredPathLength(Mob mob) {
        float required = 16.0F;
        PathNavigation navigation = mob.getNavigation();
        String name = navigation == null ? "" : navigation.getClass().getName();
        if (name.equals(COPPER_GOLEM_NAVIGATION) || name.equals(GHASTLING_NAVIGATION)) {
            required = 48.0F;
        }
        return Math.max(required, FollowRanges.requiredPathLength(mob));
    }

    /** Native PathNavigation.updatePathfinderMaxVisitedNodes: floor(max(follow range, required) * 16). */
    public static void update(Mob mob) {
        PathNavigation navigation = mob.getNavigation();
        if (navigation == null) {
            return;
        }
        float length = Math.max((float) mob.getAttributeValue(Attributes.FOLLOW_RANGE), requiredPathLength(mob));
        ((PathFinderAccessor) ((PathNavigationAccessor) navigation).vbparity$garden$pathFinder()).vbparity$garden$setMaxVisitedNodes(Mth.floor(length * 16.0F));
    }
}
