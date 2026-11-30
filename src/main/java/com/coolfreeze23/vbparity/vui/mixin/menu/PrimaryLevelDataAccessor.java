package com.coolfreeze23.vbparity.vui.mixin.menu;

import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PrimaryLevelData.class)
public interface PrimaryLevelDataAccessor {
    @Accessor("settings")
    LevelSettings vbp$settings();

    @Accessor("settings")
    void vbp$setSettings(LevelSettings settings);
}
