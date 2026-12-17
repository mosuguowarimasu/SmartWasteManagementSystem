package com.wms.common;

/**
 * shared by server and sensor simulator: sensors are devices, not users, so they dont log in.
 * they send a device key in a header instead
 */
public final class SensorConfig {

    public static final String KEY_HEADER = "X-Sensor-Key";
    // prototype only, same idea as the default staff password. SENSOR_KEY env replaces it
    public static final String DEFAULT_KEY = "swms-sensor-dev-key";

    private SensorConfig() {
    }

    public static String key() {
        String fromEnv = System.getenv("SENSOR_KEY");
        return fromEnv == null || fromEnv.isBlank() ? DEFAULT_KEY : fromEnv;
    }
}
