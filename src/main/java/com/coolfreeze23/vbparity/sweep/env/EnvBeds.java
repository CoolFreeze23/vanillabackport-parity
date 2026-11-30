package com.coolfreeze23.vbparity.sweep.env;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Helpers for the native {@code gameplay/bed_rule} hooks. */
public final class EnvBeds {
    private static final Component NO_SLEEP = Component.translatable("block.minecraft.bed.no_sleep");

    private EnvBeds() {
    }

    /** The bed rule at a block, or null when the 1.21.1 code applies. */
    @Nullable
    public static BedRule rule(Level level, BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        if (system == null) {
            return null;
        }
        // 26.3: a straw bed sleeps by gameplay/straw_bed_rule.
        if (level.getBlockState(pos).getBlock() instanceof com.blackgear.vanillabackport.common.level.blocks.StrawBedBlock) {
            return system.getValue(EnvAttributes.STRAW_BED_RULE, pos).asSleepRule();
        }
        return system.getValue(EnvAttributes.BED_RULE, pos);
    }

    /** The 26.3 straw bed rule at a block, or null when the 1.21.1 / VB code applies. */
    @Nullable
    public static StrawBedRule strawRule(Level level, BlockPos pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? null : system.getValue(EnvAttributes.STRAW_BED_RULE, pos);
    }

    @Nullable
    public static BedRule rule(Level level, Vec3 pos) {
        EnvSystem system = EnvRuntime.system(level);
        return system == null ? null : system.getValue(EnvAttributes.BED_RULE, pos);
    }

    /**
     * Native {@code rule.asProblem()} in 1.21.1's enum: no message → NOT_POSSIBLE_HERE, the vanilla "no sleep" message →
     * NOT_POSSIBLE_NOW; another message is shown to the player now (native shows it from BedBlock) and NOT_POSSIBLE_HERE
     * (which has no message) is returned so it is not shown twice.
     */
    public static Player.BedSleepingProblem asProblem(BedRule rule, Player player) {
        if (rule.errorMessage().isEmpty()) {
            return Player.BedSleepingProblem.NOT_POSSIBLE_HERE;
        }
        Component message = rule.errorMessage().get();
        if (message.equals(NO_SLEEP)) {
            return Player.BedSleepingProblem.NOT_POSSIBLE_NOW;
        }
        player.displayClientMessage(message, true);
        return Player.BedSleepingProblem.NOT_POSSIBLE_HERE;
    }
}
