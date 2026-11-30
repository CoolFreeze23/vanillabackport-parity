package com.coolfreeze23.vbparity.vui.debug;

import com.coolfreeze23.vbparity.vui.mixin.client.DebugScreenOverlayAccessor;
import com.coolfreeze23.vbparity.vui.mixin.client.LightTextureAccessor;
import com.google.common.base.Strings;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;

/**
 * Native 26.2 DebugScreenOverlay.extractRenderState on the 1.21.1 overlay: the lines of the enabled entries (sorted by
 * id), priority lines alternating columns, regular lines split in half, groups split by count, the native footer
 * with the bound keys, the charts, and the new lightmap view. The NeoForge DebugText event still fires with both
 * columns so other mods' lines are kept.
 */
public final class NativeDebugOverlay {
    private NativeDebugOverlay() {
    }

    public static boolean renderLightmapTexture;
    public static boolean drawingOverScreen;

    public static void render(DebugScreenOverlay overlay, GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        DebugEntryList entries = DebugEntryList.get();
        List<ResourceLocation> visible = entries.getCurrentlyEnabled();
        if (visible.isEmpty()) {
            return;
        }
        DebugScreenOverlayAccessor access = (DebugScreenOverlayAccessor) overlay;
        mc.getProfiler().push("debug");
        ChunkPos chunkPos = mc.getCameraEntity() != null && mc.level != null ? new ChunkPos(mc.getCameraEntity().blockPosition()) : null;
        if (!Objects.equals(access.vbp$lastPos(), chunkPos)) {
            access.vbp$setLastPos(chunkPos);
            overlay.clearChunkCache();
        }
        List<String> left = new ArrayList<>();
        List<String> right = new ArrayList<>();
        Map<ResourceLocation, Collection<String>> groups = new LinkedHashMap<>();
        List<String> regular = new ArrayList<>();
        NativeDebugEntries.Displayer displayer = new NativeDebugEntries.Displayer() {
            @Override
            public void addPriorityLine(String line) {
                if (left.size() > right.size()) {
                    right.add(line);
                } else {
                    left.add(line);
                }
            }

            @Override
            public void addLine(String line) {
                regular.add(line);
            }

            @Override
            public void addToGroup(ResourceLocation group, Collection<String> lines) {
                groups.computeIfAbsent(group, k -> new ArrayList<>()).addAll(lines);
            }

            @Override
            public void addToGroup(ResourceLocation group, String line) {
                groups.computeIfAbsent(group, k -> new ArrayList<>()).add(line);
            }
        };
        if (mc.level != null && chunkPos != null) {
            Level level = access.vbp$getLevel();
            var clientChunk = access.vbp$getClientChunk();
            var serverChunk = access.vbp$getServerChunk();
            for (ResourceLocation id : visible) {
                NativeDebugEntries.Entry entry = NativeDebugEntries.get(id);
                if (entry != null) {
                    entry.display().display(displayer, level, clientChunk, serverChunk);
                }
            }
        }
        if (!left.isEmpty()) {
            left.add("");
        }
        if (!right.isEmpty()) {
            right.add("");
        }
        if (!regular.isEmpty()) {
            int mid = (regular.size() + 1) / 2;
            left.addAll(regular.subList(0, mid));
            right.addAll(regular.subList(mid, regular.size()));
            left.add("");
            if (mid < regular.size()) {
                right.add("");
            }
        }
        List<Collection<String>> finalGroups = new ArrayList<>(groups.values());
        if (!finalGroups.isEmpty()) {
            int mid = (finalGroups.size() + 1) / 2;
            for (int i = 0; i < finalGroups.size(); i++) {
                Collection<String> lines = finalGroups.get(i);
                if (!lines.isEmpty()) {
                    if (i < mid) {
                        left.addAll(lines);
                        left.add("");
                    } else {
                        right.addAll(lines);
                        right.add("");
                    }
                }
            }
        }
        boolean overlayVisible = entries.isOverlayVisible();
        if (overlayVisible) {
            left.add("");
            boolean hasServer = mc.getSingleplayerServer() != null;
            KeyMapping modifier = DebugKeys.MODIFIER;
            left.add("Debug charts: " + formatChart(modifier, DebugKeys.PROFILING_CHART, "Profiler", access.vbp$renderProfilerChart()) + "; "
                + formatChart(modifier, DebugKeys.FPS_CHARTS, hasServer ? "FPS + TPS" : "FPS", access.vbp$renderFpsCharts()) + ";");
            left.add(formatChart(modifier, DebugKeys.NETWORK_CHARTS, !mc.isLocalServer() ? "Bandwidth + Ping" : "Ping", access.vbp$renderNetworkCharts())
                + "; " + formatChart(modifier, DebugKeys.LIGHTMAP_TEXTURE, "Lightmap", renderLightmapTexture));
            left.add("To edit: press " + formatKeybind(modifier, DebugKeys.DEBUG_OPTIONS));
        }
        var event = new net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent.DebugText(mc.getWindow(), graphics, mc.getTimer(), left, right);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        graphics.drawManaged(() -> {
            renderLines(graphics, mc.font, left, true);
            renderLines(graphics, mc.font, right, false);
        });
        if (overlayVisible && access.vbp$renderFpsCharts() && !mc.options.hideGui) {
            int width = graphics.guiWidth();
            int max = width / 2;
            access.vbp$fpsChart().drawChart(graphics, 0, access.vbp$fpsChart().getWidth(max));
            if (overlay.getTickTimeLogger().size() > 0) {
                int w = access.vbp$tpsChart().getWidth(max);
                access.vbp$tpsChart().drawChart(graphics, width - w, w);
            }
        }
        if (overlayVisible && access.vbp$renderNetworkCharts() && mc.getConnection() != null) {
            int width = graphics.guiWidth();
            int max = width / 2;
            if (!mc.isLocalServer()) {
                access.vbp$bandwidthChart().drawChart(graphics, 0, access.vbp$bandwidthChart().getWidth(max));
            }
            int w = access.vbp$pingChart().getWidth(max);
            access.vbp$pingChart().drawChart(graphics, width - w, w);
        }
        if (overlayVisible && renderLightmapTexture) {
            renderLightmap(graphics);
        }
        mc.getProfiler().pop();
    }

    /** Native: the 16x16 lightmap drawn 64x64 at the bottom right, 2 px margin, black 1 px border, rows flipped. */
    private static void renderLightmap(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        int x = graphics.guiWidth() - 64 - 2;
        int y = graphics.guiHeight() - 64 - 2;
        graphics.fill(x - 1, y - 1, x + 64 + 1, y + 64 + 1, -16777216);
        graphics.flush();
        ResourceLocation texture = ((LightTextureAccessor) mc.gameRenderer.lightTexture()).vbp$lightTextureLocation();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(pose, x, y, 0).setUv(0.0F, 1.0F);
        buffer.addVertex(pose, x, y + 64, 0).setUv(0.0F, 0.0F);
        buffer.addVertex(pose, x + 64, y + 64, 0).setUv(1.0F, 0.0F);
        buffer.addVertex(pose, x + 64, y, 0).setUv(1.0F, 1.0F);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static String formatChart(KeyMapping modifier, KeyMapping key, String name, boolean status) {
        return formatKeybind(modifier, key) + " " + name + " " + (status ? "visible" : "hidden");
    }

    private static String formatKeybind(KeyMapping modifier, KeyMapping key) {
        return "[" + (modifier.isUnbound() ? "" : modifier.getTranslatedKeyMessage().getString() + "+") + key.getTranslatedKeyMessage().getString() + "]";
    }

    /** Same drawing as 1.21.1 renderLines / native extractLines (colour -2039584 = 0xFFE0E0E0, background 0x90505050). */
    private static void renderLines(GuiGraphics graphics, Font font, List<String> lines, boolean leftSide) {
        int height = 9;
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            if (!Strings.isNullOrEmpty(s)) {
                int w = font.width(s);
                int x = leftSide ? 2 : graphics.guiWidth() - 2 - w;
                int y = 2 + height * i;
                graphics.fill(x - 1, y - 1, x + w + 1, y + height - 1, -1873784752);
            }
        }
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            if (!Strings.isNullOrEmpty(s)) {
                int w = font.width(s);
                int x = leftSide ? 2 : graphics.guiWidth() - 2 - w;
                int y = 2 + height * i;
                graphics.drawString(font, s, x, y, -2039584, false);
            }
        }
    }
}
