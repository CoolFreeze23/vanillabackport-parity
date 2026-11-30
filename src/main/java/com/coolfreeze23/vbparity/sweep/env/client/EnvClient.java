package com.coolfreeze23.vbparity.sweep.env.client;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.misc.EndClock;
import com.coolfreeze23.vbparity.sweep.env.EnvAttribute;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvData;
import com.coolfreeze23.vbparity.sweep.env.EnvNetwork;
import com.coolfreeze23.vbparity.sweep.env.EnvProbe;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.EnvSystem;
import com.coolfreeze23.vbparity.sweep.env.NArgb;
import com.coolfreeze23.vbparity.systems.time.TimeRegistries;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Client half of the environment attributes: the data from the {@code vbparity:environment} payload, the client clocks
 * (overworld = the synced day time, End = the add-on's End clock copy, datapack clocks from
 * {@code vbparity:environment_clocks}), native {@code ClientLevel}'s lightning layers, and the camera's
 * {@link EnvProbe} (ticked at the camera position once per client tick, as native {@code Camera.tick} does).
 * <p>
 * {@link #probe} is the entry point for client render hooks: it returns null when the 1.21.1 rendering applies (no data
 * from the server, switch off, or a dimension the server marks as not rendered through attributes).
 */
public final class EnvClient implements EnvRuntime.ClientSide {
    public static final EnvClient INSTANCE = new EnvClient();
    private static final EnvProbe PROBE = new EnvProbe();
    @Nullable
    private volatile EnvData data;
    private final Map<ResourceLocation, long[]> clockTotals = new HashMap<>();
    private final Map<ResourceLocation, float[]> clockRates = new HashMap<>();
    private long clocksGameTime;

    private EnvClient() {
    }

    @Override
    @Nullable
    public EnvData data() {
        return this.data;
    }

    @Override
    public long clockTicks(Level level, ResourceLocation clock) {
        if (clock.equals(TimeRegistries.OVERWORLD.location())) {
            return level.getDayTime();
        }
        if (clock.equals(TimeRegistries.THE_END.location())) {
            return EndClock.ClientState.isSynced() ? EndClock.ClientState.current() : 0L;
        }
        synchronized (this.clockTotals) {
            long[] total = this.clockTotals.get(clock);
            float[] rate = this.clockRates.get(clock);
            if (total == null || rate == null) {
                return 0L;
            }
            // Native ClientClockManager: advanced by rate per game tick while not paused.
            long elapsed = Math.max(0L, level.getGameTime() - this.clocksGameTime);
            return rate[1] != 0.0F ? total[0] : total[0] + (long) (elapsed * rate[0]);
        }
    }

    /** Native ClientLevel.addEnvironmentAttributeLayers: lightning brightens the sky colour and sky light factor. */
    @Override
    public void addLayers(Level level, EnvSystem.Builder builder) {
        if (!(level instanceof ClientLevel clientLevel)) {
            return;
        }
        int flashColor = NArgb.color(204, 204, 255);
        builder.addTimeBasedLayer(EnvAttributes.SKY_COLOR,
                (skyColor, cacheTickId) -> clientLevel.getSkyFlashTime() > 0 ? NArgb.srgbLerp(0.22F, skyColor, flashColor) : skyColor);
        builder.addTimeBasedLayer(EnvAttributes.SKY_LIGHT_FACTOR,
                (skyFactor, cacheTickId) -> clientLevel.getSkyFlashTime() > 0 ? 1.0F : skyFactor);
    }

    void accept(EnvNetwork.Payload payload) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        CompoundTag tag = payload.data();
        if (connection == null || tag.isEmpty()) {
            this.data = null;
        } else {
            try {
                this.data = EnvData.fromNetwork(tag, connection.registryAccess());
            } catch (RuntimeException e) {
                VBParity.LOG.error("Could not read the environment attributes from the server", e);
                this.data = null;
            }
        }
        PROBE.reset();
    }

    void acceptClocks(EnvNetwork.ClocksPayload payload) {
        synchronized (this.clockTotals) {
            this.clockTotals.clear();
            this.clockRates.clear();
            CompoundTag clocks = payload.clocks();
            for (String key : clocks.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    CompoundTag c = clocks.getCompound(key);
                    this.clockTotals.put(id, new long[] {c.getLong("total_ticks")});
                    this.clockRates.put(id, new float[] {c.getFloat("rate"), c.getBoolean("paused") ? 1.0F : 0.0F});
                }
            }
            this.clocksGameTime = payload.gameTime();
        }
    }

    void clear() {
        this.data = null;
        PROBE.reset();
        synchronized (this.clockTotals) {
            this.clockTotals.clear();
            this.clockRates.clear();
        }
    }

    // ------------------------------------------------------------------ render-hook entry points

    /** The level's system for render hooks, or null when the 1.21.1 rendering applies. */
    @Nullable
    public static EnvSystem visual(@Nullable ClientLevel level) {
        return level == null ? null : EnvRuntime.visualSystem(level);
    }

    /** The camera probe's value (native {@code camera.attributeProbe().getValue}), or null when 1.21.1 applies. */
    @Nullable
    public static <Value> Value probe(@Nullable ClientLevel level, EnvAttribute<Value> attribute, float partialTicks) {
        if (visual(level) == null) {
            return null;
        }
        return PROBE.getValue(attribute, partialTicks);
    }

    public static Vec3 rgb(int color) {
        return NArgb.vec(color);
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            EnvRuntime.client = INSTANCE;
            EnvNetwork.clientHandler = INSTANCE::accept;
            EnvNetwork.clientClocksHandler = INSTANCE::acceptClocks;
        }
    }

    @EventBusSubscriber(modid = VBParity.MOD_ID, value = Dist.CLIENT)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            INSTANCE.clear();
        }

        /** Native Camera.tick: the probe samples the level at the camera position once per tick. */
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel level = mc.level;
            if (level == null || INSTANCE.data == null) {
                PROBE.reset();
                return;
            }
            EnvRuntime.invalidateTick(level);
            PROBE.tick(level, mc.gameRenderer.getMainCamera().getPosition());
        }
    }
}
