package pl.dawcou.astrars.gates.data;

import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

public final class GateRecords {
    private GateRecords() {}

    private record Position(String world, int x, int y, int z) {}
    private static JsonObject indexedGates;
    private static int indexedSize;
    private static Map<Position, String> positions = Map.of();

    public static String type(String key) {
        int separator = key == null ? -1 : key.lastIndexOf(':');
        if (separator <= 0 || separator == key.length() - 1) return "";
        try {
            if (Integer.parseInt(key.substring(separator + 1)) < 1) return "";
        } catch (NumberFormatException exception) {
            return "";
        }
        return key.substring(0, separator).toUpperCase(Locale.ROOT);
    }

    public static Location location(JsonObject gate) {
        try {
            if (gate == null || !gate.has("loc") || !gate.get("loc").isJsonObject()) return null;
            JsonObject loc = gate.getAsJsonObject("loc");
            World world = Bukkit.getWorld(loc.get("world").getAsString());
            if (world == null) return null;
            return new Location(world, loc.get("x").getAsInt(), loc.get("y").getAsInt(), loc.get("z").getAsInt());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    public static void setLocation(JsonObject gate, Location location) {
        invalidate();
        JsonObject loc = new JsonObject();
        loc.addProperty("world", location.getWorld().getName());
        loc.addProperty("x", location.getBlockX());
        loc.addProperty("y", location.getBlockY());
        loc.addProperty("z", location.getBlockZ());
        gate.add("loc", loc);
    }

    public static synchronized void invalidate() {
        indexedGates = null;
    }

    public static synchronized String keyAt(JsonObject gates, Location location) {
        if (gates == null || location == null || location.getWorld() == null) return null;
        if (indexedGates != gates || indexedSize != gates.size()) {
            Map<Position, String> rebuilt = new HashMap<>();
            for (var entry : gates.entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                JsonObject gate = entry.getValue().getAsJsonObject();
                if (!gate.has("loc") || !gate.get("loc").isJsonObject()) continue;
                JsonObject loc = gate.getAsJsonObject("loc");
                try {
                    rebuilt.put(new Position(loc.get("world").getAsString(), loc.get("x").getAsInt(),
                            loc.get("y").getAsInt(), loc.get("z").getAsInt()), entry.getKey());
                } catch (RuntimeException ignored) {}
            }
            positions = rebuilt;
            indexedGates = gates;
            indexedSize = gates.size();
        }
        return positions.get(new Position(location.getWorld().getName(), location.getBlockX(),
                location.getBlockY(), location.getBlockZ()));
    }

    public static JsonObject at(JsonObject gates, Location location) {
        String key = keyAt(gates, location);
        return key == null ? null : gates.getAsJsonObject(key);
    }

    public static String nextKey(JsonObject gates, String type) {
        String prefix = type.toUpperCase(Locale.ROOT) + ":";
        int index = 1;
        while (gates.has(prefix + index)) index++;
        return prefix + index;
    }
}
