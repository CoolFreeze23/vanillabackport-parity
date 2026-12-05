package com.coolfreeze23.vbparity.lclient.sound;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.Util;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.ALUtil;

/**
 * Native 26.2 DeviceList + PollingDeviceTracker: the device list (default device and all devices) is re-queried on the
 * IO pool at most once a second, or at once when the current device was lost. Native also has a callback tracker for
 * OpenAL Soft's system events; the LWJGL 3.3.3 binding 1.21.1 ships has no SOFT_system_events, so polling is what a
 * native game without that extension does too.
 */
public final class NativeDeviceTracker {
    public record DeviceList(@Nullable String defaultDevice, List<String> allDevices) {
        public static final DeviceList EMPTY = new DeviceList(null, List.of());

        public static DeviceList query() {
            if (!ALC10.alcIsExtensionPresent(0L, "ALC_ENUMERATE_ALL_EXT")) {
                return EMPTY;
            }
            List<String> all = Objects.requireNonNullElse(ALUtil.getStringList(0L, 4115), List.of());
            return new DeviceList(ALC10.alcGetString(0L, 4114), all);
        }
    }

    private static final long CHECK_INTERVAL_MS = 1000L;
    private static volatile DeviceList deviceList;
    private static final AtomicBoolean UPDATE_PENDING = new AtomicBoolean();
    private static long lastCheckTime;
    @Nullable
    private static DeviceList lastSeen;

    private NativeDeviceTracker() {
    }

    public static DeviceList currentDevices() {
        DeviceList list = deviceList;
        if (list == null) {
            list = DeviceList.query();
            deviceList = list;
            lastCheckTime = Util.getMillis();
        }
        return list;
    }

    public static void forceRefresh() {
        lastCheckTime = Util.getMillis();
        deviceList = DeviceList.query();
    }

    public static void tick() {
        if (Util.getMillis() - lastCheckTime >= CHECK_INTERVAL_MS) {
            lastCheckTime = Util.getMillis();
            if (UPDATE_PENDING.compareAndSet(false, true)) {
                Util.ioPool().execute(() -> {
                    deviceList = DeviceList.query();
                    UPDATE_PENDING.set(false);
                });
            }
        }
    }

    /**
     * Native SoundEngine.shouldChangeDevice after the lost-device check: on a change of the device list, switch if the
     * current device disappeared, if "default" is selected and the current device is no longer the default, or if the
     * selected device became available.
     */
    public static boolean shouldChangeDevice(String currentDeviceName, String selectedDevice, org.slf4j.Logger logger) {
        tick();
        DeviceList current = currentDevices();
        if (lastSeen == null) {
            lastSeen = current;
            return false;
        }
        boolean change = false;
        if (!current.equals(lastSeen)) {
            if (!current.allDevices().contains(currentDeviceName)) {
                logger.info("Current audio device has disapeared!");
                change = true;
            }
            if (selectedDevice.isEmpty()) {
                if (!Objects.equals(currentDeviceName, current.defaultDevice())) {
                    logger.info("System default audio device has changed!");
                    change = true;
                }
            } else if (!Objects.equals(currentDeviceName, selectedDevice) && current.allDevices().contains(selectedDevice)) {
                logger.info("Preferred audio device has become available!");
                change = true;
            }
            lastSeen = current;
        }
        return change;
    }
}
