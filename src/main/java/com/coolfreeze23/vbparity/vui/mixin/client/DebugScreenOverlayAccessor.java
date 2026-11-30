package com.coolfreeze23.vbparity.vui.mixin.client;

import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debugchart.BandwidthDebugChart;
import net.minecraft.client.gui.components.debugchart.FpsDebugChart;
import net.minecraft.client.gui.components.debugchart.PingDebugChart;
import net.minecraft.client.gui.components.debugchart.TpsDebugChart;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DebugScreenOverlay.class)
public interface DebugScreenOverlayAccessor {
    @Accessor("renderDebug")
    boolean vbp$renderDebug();

    @Accessor("renderDebug")
    void vbp$setRenderDebug(boolean value);

    @Accessor("renderFpsCharts")
    boolean vbp$renderFpsCharts();

    @Accessor("renderFpsCharts")
    void vbp$setRenderFpsCharts(boolean value);

    @Accessor("renderNetworkCharts")
    boolean vbp$renderNetworkCharts();

    @Accessor("renderNetworkCharts")
    void vbp$setRenderNetworkCharts(boolean value);

    @Accessor("renderProfilerChart")
    boolean vbp$renderProfilerChart();

    @Accessor("fpsChart")
    FpsDebugChart vbp$fpsChart();

    @Accessor("tpsChart")
    TpsDebugChart vbp$tpsChart();

    @Accessor("pingChart")
    PingDebugChart vbp$pingChart();

    @Accessor("bandwidthChart")
    BandwidthDebugChart vbp$bandwidthChart();

    @Accessor("lastPos")
    ChunkPos vbp$lastPos();

    @Accessor("lastPos")
    void vbp$setLastPos(ChunkPos pos);

    @Invoker("getLevel")
    Level vbp$getLevel();

    @Invoker("getClientChunk")
    LevelChunk vbp$getClientChunk();

    @Invoker("getServerChunk")
    LevelChunk vbp$getServerChunk();
}
