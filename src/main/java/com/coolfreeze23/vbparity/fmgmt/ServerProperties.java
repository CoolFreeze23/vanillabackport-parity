package com.coolfreeze23.vbparity.fmgmt;

import com.coolfreeze23.vbparity.fmgmt.mixin.DedicatedServerAccessor;
import com.coolfreeze23.vbparity.fmgmt.mixin.SettingsInvoker;
import java.util.Properties;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;

/**
 * Writes one server.properties key the way the current game's {@code Settings.MutableValue.update} does: a copy of the
 * properties with the new value is reloaded into a new {@code DedicatedServerProperties}, which
 * {@code DedicatedServerSettings.update} stores to the file.
 */
public final class ServerProperties {
    private ServerProperties() {
    }

    public static void set(DedicatedServer server, String key, String value) {
        ((DedicatedServerAccessor) server).vbp$settings().update(properties -> {
            SettingsInvoker invoker = (SettingsInvoker) properties;
            Properties copy = invoker.vbp$cloneProperties();
            copy.setProperty(key, value);
            return (DedicatedServerProperties) invoker.vbp$reload(server.registryAccess(), copy);
        });
    }
}
