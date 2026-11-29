package com.coolfreeze23.vbparity.ai.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.animal.nautilus.ZombieNautilus;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/**
 * AI-MNT-10: native Drowned.rideTick turns the rider's body with the PathfinderMob it rides. Applied to drowned on a
 * zombie nautilus (the VB jockey); HOS-Z14: on any PathfinderMob while native_drowned_riding is on.
 */
@Mixin(Drowned.class)
public abstract class DrownedRideMixin extends Zombie {
    protected DrownedRideMixin(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (this.getControlledVehicle() instanceof ZombieNautilus vehicle) {
            this.yBodyRot = vehicle.yBodyRot;
        } else if (this.getControlledVehicle() instanceof PathfinderMob vehicle && ParityConfig.on(ParityConfig.NATIVE_DROWNED_RIDING)) {
            this.yBodyRot = vehicle.yBodyRot;
        }
    }
}
