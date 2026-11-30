package com.coolfreeze23.vbparity.vui.debug;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;

/**
 * Native 26.2 rebindable debug keys (Options.keyDebug*, category "Debug") plus key.toggleGui (F1) and
 * key.toggleSpectatorShaderEffects (F4). 1.21.1 hard-codes F3 and the combination keys; the keyboard mixin maps a
 * pressed key to the action whose mapping it matches and runs 1.21.1's handler for that action, so every native key
 * can be rebound in Controls > Key Binds like native. Saved in options.txt as key_key.debug.* like native.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class DebugKeys {
    private DebugKeys() {
    }

    public static final String CATEGORY = "key.category.minecraft.debug";

    /** Native reports debug-key conflicts only when a key was rebound; the combinations never fire on their own. */
    private static final IKeyConflictContext NO_CONFLICT = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return false;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return false;
        }
    };

    private static KeyMapping debug(String name, int key) {
        return new KeyMapping(name, NO_CONFLICT, InputConstants.Type.KEYSYM, key, CATEGORY);
    }

    public static final KeyMapping OVERLAY = debug("key.debug.overlay", 292);
    public static final KeyMapping MODIFIER = debug("key.debug.modifier", 292);
    public static final KeyMapping CRASH = debug("key.debug.crash", 67);
    public static final KeyMapping RELOAD_CHUNK = debug("key.debug.reloadChunk", 65);
    public static final KeyMapping SHOW_HITBOXES = debug("key.debug.showHitboxes", 66);
    public static final KeyMapping CLEAR_CHAT = debug("key.debug.clearChat", 68);
    public static final KeyMapping SHOW_CHUNK_BORDERS = debug("key.debug.showChunkBorders", 71);
    public static final KeyMapping SHOW_ADVANCED_TOOLTIPS = debug("key.debug.showAdvancedTooltips", 72);
    public static final KeyMapping COPY_RECREATE_COMMAND = debug("key.debug.copyRecreateCommand", 73);
    public static final KeyMapping SPECTATE = debug("key.debug.spectate", 78);
    public static final KeyMapping SWITCH_GAME_MODE = debug("key.debug.switchGameMode", 293);
    public static final KeyMapping DEBUG_OPTIONS = debug("key.debug.debugOptions", 295);
    public static final KeyMapping FOCUS_PAUSE = debug("key.debug.focusPause", 80);
    public static final KeyMapping DUMP_DYNAMIC_TEXTURES = debug("key.debug.dumpDynamicTextures", 83);
    public static final KeyMapping RELOAD_RESOURCE_PACKS = debug("key.debug.reloadResourcePacks", 84);
    public static final KeyMapping PROFILING = debug("key.debug.profiling", 76);
    public static final KeyMapping COPY_LOCATION = debug("key.debug.copyLocation", 67);
    public static final KeyMapping DUMP_VERSION = debug("key.debug.dumpVersion", 86);
    public static final KeyMapping PROFILING_CHART = debug("key.debug.profilingChart", 49);
    public static final KeyMapping FPS_CHARTS = debug("key.debug.fpsCharts", 50);
    public static final KeyMapping NETWORK_CHARTS = debug("key.debug.networkCharts", 51);
    public static final KeyMapping LIGHTMAP_TEXTURE = debug("key.debug.lightmapTexture", 52);
    public static final KeyMapping TOGGLE_GUI = new KeyMapping("key.toggleGui", NO_CONFLICT, InputConstants.Type.KEYSYM, 290, "key.categories.misc");
    public static final KeyMapping TOGGLE_SPECTATOR_SHADER_EFFECTS = new KeyMapping("key.toggleSpectatorShaderEffects", NO_CONFLICT,
        InputConstants.Type.KEYSYM, 293, "key.categories.misc");

    /** The combination keys, each with the 1.21.1 key code its action is handled under (handleDebugKeys switch). */
    public record Combo(KeyMapping mapping, int legacyKey) {
    }

    public static final List<Combo> COMBOS = List.of(
        new Combo(RELOAD_CHUNK, 65), new Combo(SHOW_HITBOXES, 66), new Combo(CLEAR_CHAT, 68), new Combo(SHOW_CHUNK_BORDERS, 71),
        new Combo(SHOW_ADVANCED_TOOLTIPS, 72), new Combo(COPY_RECREATE_COMMAND, 73), new Combo(SPECTATE, 78), new Combo(SWITCH_GAME_MODE, 293),
        new Combo(DEBUG_OPTIONS, -1), new Combo(FOCUS_PAUSE, 80), new Combo(DUMP_DYNAMIC_TEXTURES, 83), new Combo(RELOAD_RESOURCE_PACKS, 84),
        new Combo(PROFILING, 76), new Combo(COPY_LOCATION, 67), new Combo(DUMP_VERSION, -1), new Combo(PROFILING_CHART, 49),
        new Combo(FPS_CHARTS, 50), new Combo(NETWORK_CHARTS, 51), new Combo(LIGHTMAP_TEXTURE, -1));

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OVERLAY);
        event.register(MODIFIER);
        event.register(CRASH);
        for (Combo combo : COMBOS) {
            event.register(combo.mapping());
        }
        event.register(TOGGLE_GUI);
        event.register(TOGGLE_SPECTATOR_SHADER_EFFECTS);
    }

    /** The keyboard key code a mapping is bound to, or -1 when it is unbound or on the mouse. */
    public static int keyCode(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        return key.getType() == InputConstants.Type.KEYSYM ? key.getValue() : -1;
    }

    public static boolean matches(KeyMapping mapping, int key) {
        int code = keyCode(mapping);
        return code != -1 && code == key;
    }
}
