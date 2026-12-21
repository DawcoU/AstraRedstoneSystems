package pl.dawcou.astrars.gates.types.computer.device;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import pl.dawcou.astrars.file.GateDataManager;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class DeviceRegistry {

    private final GateDataManager manager;

    public DeviceRegistry(GateDataManager manager) {
        this.manager = manager;
    }

    public String generateId(String type) {
        String normalizedType = type.toUpperCase(Locale.ROOT);

        if (!normalizedType.equals("CPU") && !normalizedType.equals("MONITOR")
                && !normalizedType.equals("HDD") && !normalizedType.equals("GPIO")
                && !normalizedType.equals("DATA_GPIO")) {
            throw new IllegalArgumentException("Unsupported device type: " + type);
        }

        String prefix = normalizedType + "_";
        Set<Integer> usedIds = new HashSet<>();

        JsonObject gates = manager.getGates();
        if (gates == null) return prefix + "1";

        for (var entry : gates.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;

            JsonObject gate = entry.getValue().getAsJsonObject();

            if (!gate.has("id")) continue;

            JsonElement idElement = gate.get("id");
            if (!idElement.isJsonPrimitive() || !idElement.getAsJsonPrimitive().isString()) continue;

            String id = idElement.getAsString().toUpperCase(Locale.ROOT);

            if (!id.startsWith(prefix)) continue;

            try {
                int number = Integer.parseInt(id.substring(prefix.length()));
                if (number > 0) usedIds.add(number);
            } catch (NumberFormatException ignored) {}
        }

        int nextId = 1;

        while (usedIds.contains(nextId)) {
            nextId++;
        }

        return prefix + nextId;
    }

    public DeviceLookup findById(String id) {
        if (id == null || id.isBlank()) {
            return new DeviceLookup(LookupStatus.NOT_FOUND, null, null);
        }

        JsonObject gates = manager.getGates();
        if (gates == null) {
            return new DeviceLookup(LookupStatus.NOT_FOUND, null, null);
        }

        String normalizedId = id.toUpperCase(Locale.ROOT);

        String foundKey = null;
        JsonObject foundGate = null;

        for (var entry : gates.entrySet()) {
            if (!entry.getValue().isJsonObject()) continue;

            JsonObject gate = entry.getValue().getAsJsonObject();

            if (!gate.has("id")) continue;

            JsonElement idElement = gate.get("id");
            if (!idElement.isJsonPrimitive() || !idElement.getAsJsonPrimitive().isString()) continue;

            if (!idElement.getAsString().equalsIgnoreCase(normalizedId)) continue;

            if (foundGate != null) {
                return new DeviceLookup(LookupStatus.CONFLICT, null, null);
            }

            foundKey = entry.getKey();
            foundGate = gate;
        }

        if (foundGate == null) {
            return new DeviceLookup(LookupStatus.NOT_FOUND, null, null);
        }

        return new DeviceLookup(LookupStatus.FOUND, foundKey, foundGate);
    }

    public boolean isIdAvailable(String id) {
        return findById(id).status() == LookupStatus.NOT_FOUND;
    }

    public enum LookupStatus {
        FOUND,
        NOT_FOUND,
        CONFLICT
    }

    public record DeviceLookup(
            LookupStatus status,
            String gateKey,
            JsonObject gate
    ) {}
}
