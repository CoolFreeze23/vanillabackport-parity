package com.coolfreeze23.vbparity.rng;

import com.coolfreeze23.vbparity.sulfur.SulfurSurfaceRules;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import org.jetbrains.annotations.Nullable;

/**
 * SULFUR-44/45 with TerraBlender. VB hands its whole rule block (dappled forest + its own sulfur cave block) to
 * TerraBlender's BEFORE_BEDROCK stage, so the native sulfur placement (SulfurSurfaceRules.merge) never applied there.
 * Now VB's stage addition is a rule that never matches, and TerraBlender's default overworld rule (TBSurfaceRuleData,
 * which every overworld-like preset uses under TerraBlender) is rebuilt with the same native merge as without
 * TerraBlender. TerraBlender builds that rule as [BEFORE_BEDROCK additions, bedrock_floor, (AFTER_BEDROCK + ) main,
 * deepslate]; with no other mod's stage additions it has the vanilla shape. If another mod adds stage rules the shape
 * differs; then VB's rule is put first, where VB's stage addition used to sit.
 */
public final class TerraBlenderSulfur {
    @Nullable
    private static SurfaceRules.RuleSource vbRule;
    private static boolean logged;

    private TerraBlenderSulfur() {
    }

    /** Called instead of VB's makeRules() for its TerraBlender stage addition. */
    public static SurfaceRules.RuleSource takeVbRule(SurfaceRules.RuleSource real) {
        vbRule = real;
        return never();
    }

    /** A rule whose condition is never true (below the bottom of the world). */
    public static SurfaceRules.RuleSource never() {
        return SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.yBlockCheck(VerticalAnchor.bottom(), 0)), SurfaceRules.state(Blocks.STONE.defaultBlockState()));
    }

    public static SurfaceRules.RuleSource rebuild(SurfaceRules.RuleSource terraBlenderOverworld) {
        return rebuild(terraBlenderOverworld, vbRule);
    }

    public static SurfaceRules.RuleSource rebuild(SurfaceRules.RuleSource terraBlenderOverworld, @Nullable SurfaceRules.RuleSource vb) {
        if (vb == null) {
            return terraBlenderOverworld;
        }
        SurfaceRules.RuleSource merged = SulfurSurfaceRules.merge(terraBlenderOverworld, List.of(vb));
        if (!logged) {
            logged = true;
            com.coolfreeze23.vbparity.VBParity.LOG.info("TerraBlender overworld surface rule: {}",
                merged != null ? "native sulfur placement" : "other stage rules present, VB's rule first");
        }
        return merged != null ? merged : SurfaceRules.sequence(vb, terraBlenderOverworld);
    }
}
