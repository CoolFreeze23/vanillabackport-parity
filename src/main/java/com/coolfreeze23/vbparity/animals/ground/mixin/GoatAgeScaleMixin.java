package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.NativeBabyDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** PAS-DS-06: native baby goat age scale 0.55 (1.21.1: the default 0.5). */
@Mixin(Goat.class)
public abstract class GoatAgeScaleMixin extends Animal {
    protected GoatAgeScaleMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Override
    public float getAgeScale() {
        return this.isBaby() && NativeBabyDimensions.on() ? 0.55F : super.getAgeScale();
    }
}
