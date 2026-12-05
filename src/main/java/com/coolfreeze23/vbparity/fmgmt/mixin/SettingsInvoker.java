package com.coolfreeze23.vbparity.fmgmt.mixin;

import java.util.Properties;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.dedicated.Settings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Settings.class)
public interface SettingsInvoker {
    @Invoker("cloneProperties")
    Properties vbp$cloneProperties();

    @Invoker("reload")
    Settings<?> vbp$reload(RegistryAccess registryAccess, Properties properties);
}
