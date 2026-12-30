package pl.dawcou.astraRS.gates.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;

import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

public final class GateRecords {
    private GateRecords() {}

    private static GateDataManager manager() {
        AstraRS plugin = AstraRS.getInstance();
        return plugin == null ? null : plugin.getGateDataManager();
    }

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
            GateDataManager manager = manager();
            JsonElement location = manager == null ? null : manager.getElement(gate, "loc");
            if (location == null || !location.isJsonObject()) return null;
            JsonObject loc = location.getAsJsonObject();
            World world = Bukkit.getWorld(manager.getString(loc, "world", ""));
            if (world == null) return null;
            return new Location(world, manager.getInt(loc, "x", 0), manager.getInt(loc, "y", 0), manager.getInt(loc, "z", 0));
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
            GateDataManager manager = manager();
            for (var entry : gates.entrySet()) {
                JsonObject gate = manager == null ? null : manager.getGate(entry.getKey());
                if (gate == null) continue;
                JsonElement locationElement = manager == null ? null : manager.getElement(gate, "loc");
                if (locationElement == null || !locationElement.isJsonObject()) continue;
                JsonObject loc = locationElement.getAsJsonObject();
                try {
                    rebuilt.put(new Position(manager.getString(loc, "world", ""), manager.getInt(loc, "x", 0),
                            manager.getInt(loc, "y", 0), manager.getInt(loc, "z", 0)), entry.getKey());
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
        GateDataManager manager = manager();
        return key == null || manager == null ? null : manager.getGate(key);
    }

}
