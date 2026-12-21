package pl.dawcou.astrars.gates.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public final class GateBooleanState {
    private GateBooleanState() {}

    public static boolean read(JsonObject gate) {
        JsonElement output = gate == null ? null : gate.get("out");
        return output != null && output.isJsonPrimitive()
                && output.getAsJsonPrimitive().isBoolean() && output.getAsBoolean();
    }

    public static boolean set(JsonObject gate, boolean value) {
        JsonElement output = gate.get("out");
        if (output != null && output.isJsonPrimitive()
                && output.getAsJsonPrimitive().isBoolean() && output.getAsBoolean() == value) return false;
        gate.addProperty("out", value);
        return true;
    }
}
