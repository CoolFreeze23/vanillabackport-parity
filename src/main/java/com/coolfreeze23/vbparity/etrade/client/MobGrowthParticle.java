package com.coolfreeze23.vbparity.etrade.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Native {@code SimpleVerticalParticle} (26.2) for {@code pause_mob_growth} (downwards) and {@code reset_mob_growth}
 * (upwards): the given speed plus or minus 0.03 vertically, no gravity, size times 0.5-1.1, 8 ticks, opaque.
 */
public final class MobGrowthParticle extends TextureSheetParticle {
    private MobGrowthParticle(ClientLevel level, double x, double y, double z, double xa, double ya, double za, boolean upwards) {
        super(level, x, y, z, xa, ya, za);
        this.xd = xa;
        this.zd = za;
        this.yd = ya;
        this.gravity = 0.0F;
        this.yd += upwards ? 0.03 : -0.03;
        this.quadSize = this.quadSize * (this.random.nextFloat() * 0.6F + 0.5F);
        this.lifetime = 8;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprite, boolean upwards) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xa, double ya, double za) {
            MobGrowthParticle particle = new MobGrowthParticle(level, x, y, z, xa, ya, za, this.upwards);
            particle.pickSprite(this.sprite);
            return particle;
        }
    }
}
