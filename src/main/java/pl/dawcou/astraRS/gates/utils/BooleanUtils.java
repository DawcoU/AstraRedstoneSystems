package pl.dawcou.astraRS.gates.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import pl.dawcou.astraRS.AstraRS;

class BooleanUtils {
    static boolean readBoolean(JsonObject json, String key, boolean fallback) {
        AstraRS plugin = AstraRS.getInstance();
        JsonElement element = plugin == null || plugin.getGateDataManager() == null
                ? null : plugin.getGateDataManager().getElement(json, key);
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) return fallback;
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        return primitive.isBoolean() ? primitive.getAsBoolean() : fallback;
    }

    static void setBooleanIfChanged(JsonObject json, String key, boolean value) {
        AstraRS plugin = AstraRS.getInstance();
        JsonElement previous = plugin == null || plugin.getGateDataManager() == null
                ? null : plugin.getGateDataManager().getElement(json, key);
        if (previous == null || !previous.isJsonPrimitive() || !previous.getAsJsonPrimitive().isBoolean() || previous.getAsBoolean() != value) {
            if (plugin != null && plugin.getGateDataManager() != null) {
                plugin.getGateDataManager().setGateField(json, key, value);
            }
        }
    }
}
