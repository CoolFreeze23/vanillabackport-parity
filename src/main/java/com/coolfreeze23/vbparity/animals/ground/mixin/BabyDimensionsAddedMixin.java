package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** PAS-DS-06: native getDefaultDimensions overrides that 1.21.1 lacks (armadillo, axolotl, ocelot, strider). */
@Mixin({Armadillo.class, Axolotl.class, Ocelot.class, Strider.class})
public abstract class BabyDimensionsAddedMixin extends AgeableMob {
    protected BabyDimensionsAddedMixin(EntityType<? extends AgeableMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions baby = NativeBabyDimensions.baby(this, pose);
        return baby != null ? baby : super.getDefaultDimensions(pose);
    }
}
