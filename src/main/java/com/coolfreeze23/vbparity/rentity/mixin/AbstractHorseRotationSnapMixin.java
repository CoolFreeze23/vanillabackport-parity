package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * RES-ENT-M07: native AbstractHorse.addPassenger snaps every new rider to the mount's view rotation
 * (absSnapRotationTo: yaw % 360, clamped pitch, old rotation too).
 */
@Mixin(AbstractHorse.class)
public abstract class AbstractHorseRotationSnapMixin extends Animal {
    protected AbstractHorseRotationSnapMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (REntity.on(ParityConfig.NATIVE_MOUNT_ROTATION_SNAP)) {
            passenger.absRotateTo(this.getViewYRot(0.0F), this.getViewXRot(0.0F));
        }
    }
}
