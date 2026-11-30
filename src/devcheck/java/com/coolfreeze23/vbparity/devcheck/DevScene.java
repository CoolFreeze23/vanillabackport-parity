package com.coolfreeze23.vbparity.devcheck;

import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;

/**
 * An alternative devcheck scene, chosen with the environment variable {@code VBP_SCENE=<name>} (class
 * {@code com.coolfreeze23.vbparity.devcheck.Scene<Name>}, first letter upper-cased, with a public no-arg constructor).
 * Without the variable the default scene runs.
 */
public interface DevScene {
    /** Runs on the server thread at world tick 60. */
    void stage(ServerPlayer player);

    /** Runs on the client every world tick from 61 on; return true when the scene is done (the client then quits). */
    boolean tick(Minecraft mc, int worldTicks);

    static DevScene load() {
        String name = System.getenv("VBP_SCENE");
        if (name == null || name.isBlank()) {
            return null;
        }
        String cls = "com.coolfreeze23.vbparity.devcheck.Scene" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
        try {
            return (DevScene) Class.forName(cls).getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("devcheck scene " + cls, e);
        }
    }
}
