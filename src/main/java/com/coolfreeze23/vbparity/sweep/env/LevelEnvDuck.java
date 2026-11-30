package com.coolfreeze23.vbparity.sweep.env;

import org.jetbrains.annotations.Nullable;

/** Fields added to every Level by {@code mixin.LevelEnvMixin}: the level's attribute system and the data it was built from. */
public interface LevelEnvDuck {
    @Nullable
    EnvData vbparity$envData();

    @Nullable
    EnvSystem vbparity$envSystem();

    void vbparity$setEnv(@Nullable EnvData data, @Nullable EnvSystem system);
}
