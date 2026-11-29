package com.coolfreeze23.vbparity.vclient.mixin.client;

import com.coolfreeze23.vbparity.systems.time.WorldBorderTicks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * SYS-21 client leftover: with the border moving on game ticks (systems/time), native WorldBorder.getMinX(partialTick)
 * etc. draw it between the previous and the current tick's size ({@code lerp(partial, previousSize, size)} around the
 * centre, clamped to the absolute max size), so the drawn wall glides instead of stepping once per tick. Only the
 * renderer uses the interpolated edges, like native WorldBorderRenderer; collision keeps the tick size.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererBorderLerpMixin {
    @Unique
    private static Field vbp$extentField;

    @Unique
    private static double vbp$edge(WorldBorder border, double original, boolean max, boolean xAxis) {
        try {
            if (vbp$extentField == null) {
                vbp$extentField = WorldBorder.class.getDeclaredField("extent");
                vbp$extentField.setAccessible(true);
            }
            if (vbp$extentField.get(border) instanceof WorldBorderTicks.ExtentDuck duck && duck.vbp$ticksMode()) {
                float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
                double size = Mth.lerp(partial, duck.vbp$previousSize(), border.getSize());
                double centre = xAxis ? border.getCenterX() : border.getCenterZ();
                int limit = border.getAbsoluteMaxSize();
                return Mth.clamp(centre + (max ? size : -size) / 2.0, -limit, limit);
            }
        } catch (ReflectiveOperationException e) {
            // field renamed by another mod: keep the tick size
        }
        return original;
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;getMinX()D"))
    private double vbp$minX(WorldBorder border, Operation<Double> original) {
        return vbp$edge(border, original.call(border), false, true);
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;getMaxX()D"))
    private double vbp$maxX(WorldBorder border, Operation<Double> original) {
        return vbp$edge(border, original.call(border), true, true);
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;getMinZ()D"))
    private double vbp$minZ(WorldBorder border, Operation<Double> original) {
        return vbp$edge(border, original.call(border), false, false);
    }

    @WrapOperation(method = "renderWorldBorder", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/border/WorldBorder;getMaxZ()D"))
    private double vbp$maxZ(WorldBorder border, Operation<Double> original) {
        return vbp$edge(border, original.call(border), true, false);
    }
}
