package pl.dawcou.astraRS.gates.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import pl.dawcou.astraRS.file.GateDataManager;

public final class GateBooleanState {
    private GateBooleanState() {}

    public static boolean read(GateDataManager manager, JsonObject gate) {
        JsonElement output = manager.getElement(gate, "out");
        return output != null && output.isJsonPrimitive()
                && output.getAsJsonPrimitive().isBoolean() && output.getAsBoolean();
    }

    public static boolean set(GateDataManager manager, JsonObject gate, boolean value) {
        JsonElement output = manager.getElement(gate, "out");
        if (output != null && output.isJsonPrimitive()
                && output.getAsJsonPrimitive().isBoolean() && output.getAsBoolean() == value) return false;
        manager.setGateField(gate, "out", value);
        return true;
    }
}
