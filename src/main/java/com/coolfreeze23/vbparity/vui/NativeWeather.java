package com.coolfreeze23.vbparity.vui;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Native ClientLevel.tickWeatherEffects (26.2): rain splash particles and rain sounds over the "Weather Radius"
 * square (count 0.225 * diameter^2 * rain^2, halved for Decreased particles), seeded from the game time. 1.21.1 used a
 * fixed 21x21 square, 100 * rain^2 particles (rain halved again on Fast graphics) and the renderer's frame tick seed.
 */
public final class NativeWeather {
    private NativeWeather() {
    }

    private static int rainSoundTime;

    public static void tick(LevelRenderer renderer, Camera camera) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        if (level.effects().tickRain(level, (int) level.getGameTime(), camera)) {
            return;
        }
        ParticleStatus particleStatus = mc.options.particles().get();
        int weatherRadius = NativeOptions.WEATHER_RADIUS.get();
        float rainLevel = level.getRainLevel(1.0F);
        if (rainLevel <= 0.0F) {
            return;
        }
        RandomSource random = RandomSource.create(level.getGameTime() * 312987231L);
        BlockPos cameraPosition = BlockPos.containing(camera.getPosition());
        BlockPos rainParticlePosition = null;
        int weatherDiameter = 2 * weatherRadius + 1;
        int weatherArea = weatherDiameter * weatherDiameter;
        int rainParticles = (int) (0.225F * weatherArea * rainLevel * rainLevel) / (particleStatus == ParticleStatus.DECREASED ? 2 : 1);
        for (int ii = 0; ii < rainParticles; ii++) {
            int x = random.nextInt(weatherDiameter) - weatherRadius;
            int z = random.nextInt(weatherDiameter) - weatherRadius;
            BlockPos heightmapPosition = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, cameraPosition.offset(x, 0, z));
            if (heightmapPosition.getY() > level.getMinBuildHeight()
                && heightmapPosition.getY() <= cameraPosition.getY() + 10
                && heightmapPosition.getY() >= cameraPosition.getY() - 10
                && precipitationAt(level, heightmapPosition) == Biome.Precipitation.RAIN) {
                rainParticlePosition = heightmapPosition.below();
                if (particleStatus == ParticleStatus.MINIMAL) {
                    break;
                }
                double blockX = random.nextDouble();
                double blockZ = random.nextDouble();
                BlockState block = level.getBlockState(rainParticlePosition);
                FluidState fluid = level.getFluidState(rainParticlePosition);
                VoxelShape blockShape = block.getCollisionShape(level, rainParticlePosition);
                double blockTop = blockShape.max(Direction.Axis.Y, blockX, blockZ);
                double fluidTop = fluid.getHeight(level, rainParticlePosition);
                double particleY = Math.max(blockTop, fluidTop);
                ParticleOptions particle = !fluid.is(FluidTags.LAVA) && !block.is(Blocks.MAGMA_BLOCK) && !CampfireBlock.isLitCampfire(block)
                    ? ParticleTypes.RAIN : ParticleTypes.SMOKE;
                level.addParticle(particle, rainParticlePosition.getX() + blockX, rainParticlePosition.getY() + particleY,
                    rainParticlePosition.getZ() + blockZ, 0.0, 0.0, 0.0);
            }
        }
        if (rainParticlePosition != null && random.nextInt(3) < rainSoundTime++) {
            rainSoundTime = 0;
            if (rainParticlePosition.getY() > cameraPosition.getY() + 1
                && level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, cameraPosition).getY() > Mth.floor((float) cameraPosition.getY())) {
                level.playLocalSound(rainParticlePosition, SoundEvents.WEATHER_RAIN_ABOVE, SoundSource.WEATHER, 0.1F, 0.5F, false);
            } else {
                level.playLocalSound(rainParticlePosition, SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 0.2F, 1.0F, false);
            }
        }
    }

    /** Native ClientLevel.getPrecipitationAt: no precipitation over unloaded chunks. */
    private static Biome.Precipitation precipitationAt(ClientLevel level, BlockPos pos) {
        if (!level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()))) {
            return Biome.Precipitation.NONE;
        }
        return level.getBiome(pos).value().getPrecipitationAt(pos);
    }
}
