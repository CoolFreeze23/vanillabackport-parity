package com.coolfreeze23.vbparity.engine;

import com.coolfreeze23.vbparity.engine.mixin.LevelDaytimeInvoker;
import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.ServerClocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/**
 * ENG-A01: native {@code MinecraftServer.tickChildren} advances every world clock ({@code ServerClockManager.tick}) after the
 * tick functions and before any level ticks. 1.21.1 advanced the overworld day time inside {@code ServerLevel.tickTime}, after
 * the overworld's sleep check and sky-brightness update, and the add-on advanced the End and datapack clocks in
 * {@code ServerTickEvent.Pre}, before the tick functions.
 */
public final class EngineClock {
    private EngineClock() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_CLOCK_BEFORE_LEVELS);
    }

    /** Native ServerClockManager.tick, called where native calls it (only while the tick rate runs normally). */
    public static void tickClocks(MinecraftServer server) {
        if (!server.tickRateManager().runsNormally()) {
            return;
        }
        ServerLevel overworld = server.overworld();
        boolean advance = overworld.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
        if (advance && !ServerClocks.overworldPaused(server)) {
            overworld.setDayTime(overworld.getDayTime() + ((LevelDaytimeInvoker) overworld).vbp$advanceDaytime());
        }
        EndClock.advance(EndClock.data(server), advance, true);
        ServerClocks.tickDatapackClocks(server);
    }
}
