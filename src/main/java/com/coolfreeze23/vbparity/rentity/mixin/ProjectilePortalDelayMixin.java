package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** RES-ENT-P03: native Projectile.getDimensionChangingDelay returns 2 (1.21.1 inherits Entity's 300). */
@Mixin(Projectile.class)
public abstract class ProjectilePortalDelayMixin extends Entity {
    protected ProjectilePortalDelayMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public int getDimensionChangingDelay() {
        return REntity.on(ParityConfig.NATIVE_PORTAL_COOLDOWNS) ? 2 : super.getDimensionChangingDelay();
    }
}
