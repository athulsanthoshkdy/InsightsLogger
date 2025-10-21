package team.codeuniq.insightslogger.models;

import java.util.HashMap;
import java.util.Map;

public class LogEvent {
    public String type;
    public long timestamp;
    public String packageName;
    public long totalTimeInForeground;
    public String connectivity;
    public double latitude;
    public double longitude;
    public float locationAccuracy;
    public int batteryLevel;
    public boolean isCharging;
    public String audioState;
    public String customTag;

    public LogEvent() {
        this.timestamp = System.currentTimeMillis();
    }

    public Map<String, Object> toMap() {
        Map<String, Object> result = new HashMap<>();

        result.put("type", type);
        result.put("timestamp", timestamp);

        if (packageName != null) {
            result.put("package_name", packageName);
        }

        if (totalTimeInForeground > 0) {
            result.put("total_time_in_foreground", totalTimeInForeground);
        }

        if (connectivity != null) {
            result.put("connectivity", connectivity);
        }

        if (latitude != 0 && longitude != 0) {
            result.put("latitude", latitude);
            result.put("longitude", longitude);
            result.put("location_accuracy", locationAccuracy);
        }

        if (batteryLevel > 0) {
            result.put("battery_level", batteryLevel);
            result.put("is_charging", isCharging);
        }

        if (audioState != null) {
            result.put("audio_state", audioState);
        }

        if (customTag != null) {
            result.put("custom_tag", customTag);
        }

        return result;
    }
}