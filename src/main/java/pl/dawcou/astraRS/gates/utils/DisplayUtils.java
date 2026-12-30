package pl.dawcou.astraRS.gates.utils;

import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Transformation;
import pl.dawcou.astraRS.AstraRS;

import java.util.UUID;
import java.util.function.Supplier;

class DisplayUtils {

    // ============================================================
    // DISPLAY HOLOGRAM
    // ============================================================

    static String createDisplay(Location blockLoc, String outName) {
        World world = blockLoc.getWorld();
        if (world == null) return "";

        Location displayLoc = getDisplayLocation(blockLoc, outName);
        if (!displayLoc.getChunk().isLoaded()) {
            if (AstraRS.getInstance() != null && AstraRS.getInstance().isDebugEnabled()) {
                Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§cDISPLAY spawn aborted: chunk not loaded at " + displayLoc);
            }
            return "";
        }

        try {
            TextDisplay display = world.spawn(displayLoc, TextDisplay.class);

            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setShadowed(false);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setBillboard(TextDisplay.Billboard.CENTER);

            Transformation transformation = display.getTransformation();
            transformation.getScale().set(4f, 4f, 4f);
            display.setTransformation(transformation);

            String id = display.getUniqueId().toString();

            if (AstraRS.getInstance() != null && AstraRS.getInstance().isDebugEnabled()) {
                Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§aDISPLAY spawned uuid=" + id + " valid=" + display.isValid() + " at " + displayLoc);
            }

            return id;
        } catch (Throwable t) {
            if (AstraRS.getInstance() != null && AstraRS.getInstance().isDebugEnabled()) {
                Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§cDISPLAY spawn error: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            return "";
        }
    }

    static String validateDisplay(JsonObject gate, Location gateLoc) {
        if (gate == null || gateLoc == null || gateLoc.getWorld() == null) return "";

        AstraRS plugin = AstraRS.getInstance();
        if (plugin == null || plugin.getGateDataManager() == null) return "";
        String outName = plugin.getGateDataManager().getString(gate, "direction", "NORTH");

        Location displayLoc = getDisplayLocation(gateLoc, outName);

        return validateDisplayEntity(
                gate,
                "displayUUID",
                displayLoc,
                () -> createDisplay(gateLoc, outName)
        );
    }

    static void updateDisplayNumber(String uuidStr, String value) {
        updateDisplayText(uuidStr, value);
    }

    // ============================================================
    // GATE NAME HOLOGRAM
    // ============================================================

    static String createGateHologram(Location gateLoc, String gateName) {
        World world = gateLoc.getWorld();
        if (world == null) return "";

        Location holoLoc = getGateHologramLocation(gateLoc);
        if (!holoLoc.getChunk().isLoaded()) return "";

        try {
            TextDisplay display = world.spawn(holoLoc, TextDisplay.class);

            display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            display.setShadowed(true);
            display.setAlignment(TextDisplay.TextAlignment.CENTER);
            display.setBillboard(TextDisplay.Billboard.CENTER);
            display.setText(gateName != null ? gateName : "");

            Transformation transformation = display.getTransformation();
            transformation.getScale().set(1.1f, 1.1f, 1.1f);
            display.setTransformation(transformation);

            return display.getUniqueId().toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static String validateGateHologram(JsonObject gate, Location gateLoc, String gateName) {
        if (gate == null || gateLoc == null || gateLoc.getWorld() == null) return "";

        if ("DISPLAY".equalsIgnoreCase(gateName)) {
            removeGateHologram(gate);
            return "";
        }

        return validateDisplayEntity(
                gate,
                "hologramUUID",
                getGateHologramLocation(gateLoc),
                () -> createGateHologram(gateLoc, gateName)
        );
    }

    static void updateGateHologram(String uuidStr, String gateName) {
        updateDisplayText(uuidStr, gateName != null ? gateName : "");
    }

    // ============================================================
    // SHARED DISPLAY VALIDATION
    // ============================================================

    private static String validateDisplayEntity(JsonObject gate, String uuidKey, Location displayLoc, Supplier<String> creator) {
        if (gate == null || displayLoc == null || displayLoc.getWorld() == null) return "";

        AstraRS plugin = AstraRS.getInstance();
        if (plugin == null || plugin.getGateDataManager() == null) return "";
        String uuidStr = plugin.getGateDataManager().getString(gate, uuidKey, "");

        if (!displayLoc.getChunk().isLoaded()) {
            return uuidStr;
        }

        if (getValidDisplay(uuidStr) != null) {
            return uuidStr;
        }

        String newUuid = creator.get();

        if (!newUuid.isEmpty()) {
            if (plugin != null && plugin.getGateDataManager() != null) {
                plugin.getGateDataManager().setGateField(gate, uuidKey, newUuid);
            }
        }

        return newUuid;
    }

    // ------------------------------------------------------------
    // Returns valid TextDisplay entity or null
    // ------------------------------------------------------------

    private static TextDisplay getValidDisplay(String uuidStr) {
        if (uuidStr == null || uuidStr.isEmpty()) return null;

        try {
            Entity entity = Bukkit.getEntity(UUID.fromString(uuidStr));

            if (entity instanceof TextDisplay display && display.isValid()) {
                return display;
            }
        } catch (IllegalArgumentException ignored) {
        }

        return null;
    }

    // ============================================================
    // SHARED DISPLAY OPERATIONS
    // ============================================================

    private static void updateDisplayText(String uuidStr, String value) {
        TextDisplay display = getValidDisplay(uuidStr);
        if (display == null) return;

        display.setText(value != null ? value : "");
    }

    private static void removeDisplayEntity(JsonObject gate, String key) {
        if (gate == null) return;

        AstraRS plugin = AstraRS.getInstance();
        if (plugin != null && plugin.getGateDataManager() != null) {
            String uuidStr = plugin.getGateDataManager().getString(gate, key, "");

            if (!uuidStr.isEmpty()) {
                try {
                    Entity entity = Bukkit.getEntity(UUID.fromString(uuidStr));

                    if (entity != null) {
                        entity.remove();
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }

            if (plugin != null && plugin.getGateDataManager() != null) {
                plugin.getGateDataManager().removeGateField(gate, key);
            }
        }
    }

    // ============================================================
    // DISPLAY LOCATIONS
    // ============================================================

    private static Location getDisplayLocation(Location blockLoc, String outName) {
        Location displayLoc = blockLoc.clone().add(0.5, 2.0, 0.5);

        switch (outName.toUpperCase()) {
            case "NORTH" -> displayLoc.add(0, 0, -2.0);
            case "SOUTH" -> displayLoc.add(0, 0, 2.0);
            case "EAST" -> displayLoc.add(2.0, 0, 0);
            case "WEST" -> displayLoc.add(-2.0, 0, 0);
        }

        return displayLoc;
    }

    private static Location getGateHologramLocation(Location gateLoc) {
        return gateLoc.clone().add(0.5, 1.35, 0.5);
    }

    // ============================================================
    // HOLOGRAM REMOVAL
    // ============================================================

    static void removeGateHologram(JsonObject gate) {
        removeDisplayEntity(gate, "hologramUUID");
    }

    static void removeDisplay(JsonObject gate) {
        removeDisplayEntity(gate, "displayUUID");
    }
}
