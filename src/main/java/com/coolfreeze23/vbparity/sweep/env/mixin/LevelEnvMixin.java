package com.coolfreeze23.vbparity.sweep.env.mixin;

import com.coolfreeze23.vbparity.sweep.env.EnvData;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.coolfreeze23.vbparity.sweep.env.LevelEnvDuck;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Holds each level's environment-attribute system (the sky darkness itself is vworld's LevelWeatherMixin). */
@Mixin(Level.class)
public abstract class LevelEnvMixin implements LevelEnvDuck {
    @Unique
    @Nullable
    private EnvData vbparity$envData;
    @Unique
    @Nullable
    private EnvSystem vbparity$envSystem;

    @Override
    public EnvData vbparity$envData() {
        return this.vbparity$envData;
    }

    @Override
    public EnvSystem vbparity$envSystem() {
        return this.vbparity$envSystem;
    }

    @Override
    public void vbparity$setEnv(EnvData data, EnvSystem system) {
        this.vbparity$envData = data;
        this.vbparity$envSystem = system;
    }

}
