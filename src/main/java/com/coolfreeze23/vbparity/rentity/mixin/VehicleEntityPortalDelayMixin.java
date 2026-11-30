package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** RES-ENT-E01: native VehicleEntity.getDimensionChangingDelay returns 10 (1.21.1 inherits Entity's 300). */
@Mixin(VehicleEntity.class)
public abstract class VehicleEntityPortalDelayMixin extends Entity {
    protected VehicleEntityPortalDelayMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public int getDimensionChangingDelay() {
        return REntity.on(ParityConfig.NATIVE_PORTAL_COOLDOWNS) ? 10 : super.getDimensionChangingDelay();
    }
}
