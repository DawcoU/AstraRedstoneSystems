package pl.dawcou.astrars.worldedit;

import pl.dawcou.astrars.gates.data.GateRecords;
import com.google.gson.JsonObject;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.world.World;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.utils.GateUtils;

import java.util.*;

public class WorldEditGateData {

    private final AstraRS plugin;
    private final GateDataManager dataManager;

    /*
     * Metadane przypisane do clipboarda gracza.
     * Same bloki i ich transformacje należą do WorldEdit.
     */
    private final Map<UUID, Map<String, JsonObject>> clipboardGateData = new HashMap<>();

    private final Map<UUID, Deque<Map<String, GateChange>>> undoHistory = new HashMap<>();
    private final Map<UUID, Deque<Map<String, GateChange>>> redoHistory = new HashMap<>();

    private record GateChange(
            com.google.gson.JsonElement before,
            com.google.gson.JsonElement after
    ) {}

    public JsonObject captureGateState() {
        return dataManager.getGates().deepCopy();
    }

    public WorldEditGateData(AstraRS plugin, GateDataManager dataManager) {
        this.plugin = plugin;
        this.dataManager = dataManager;
    }

    public SelectionSnapshot captureSelection(org.bukkit.entity.Player player) {
        LocalSession session = getSession(player);

        if (session == null) {
            return null;
        }

        try {
            World selectionWorld = session.getSelectionWorld();

            if (selectionWorld == null) {
                return null;
            }

            Region region = session.getSelection(selectionWorld);
            org.bukkit.World bukkitWorld = BukkitAdapter.adapt(selectionWorld);

            List<GateEntry> entries = new ArrayList<>();

            for (BlockVector3 position : region) {
                Location location = new Location(
                        bukkitWorld,
                        position.x(),
                        position.y(),
                        position.z()
                );

                String gateKey = GateRecords.keyAt(dataManager.getGates(), location);
                JsonObject gate = gateKey == null ? null : dataManager.getGate(gateKey);

                if (gate == null) {
                    continue;
                }

                JsonObject copy = gate.deepCopy();
                copy.remove("displayUUID");
                copy.remove("hologramUUID");

                entries.add(new GateEntry(
                        position.x(),
                        position.y(),
                        position.z(),
                        copy, GateRecords.type(gateKey)
                ));
            }

            return new SelectionSnapshot(bukkitWorld, entries);

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Unable to read WorldEdit selection: "
                            + exception.getMessage()
            );

            return null;
        }
    }

    public void saveClipboardMetadata(org.bukkit.entity.Player player, SelectionSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }

        LocalSession session = getSession(player);

        if (session == null) {
            return;
        }

        try {
            Clipboard clipboard = session.getClipboard().getClipboard();
            BlockVector3 origin = clipboard.getOrigin();

            Map<String, JsonObject> metadata = new HashMap<>();

            for (GateEntry entry : snapshot.entries()) {
                int x = entry.x() - origin.x();
                int y = entry.y() - origin.y();
                int z = entry.z() - origin.z();

                metadata.put(
                        key(x, y, z) + ":" + entry.type(),
                        entry.data().deepCopy()
                );
            }

            clipboardGateData.put(player.getUniqueId(), metadata);

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Failed to save WorldEdit clipboard metadata: "
                            + exception.getMessage()
            );
        }
    }

    public void removeSelectionData(SelectionSnapshot snapshot) {
        if (snapshot == null || snapshot.entries().isEmpty()) {
            return;
        }

        JsonObject gates = dataManager.getGates();

        for (GateEntry entry : snapshot.entries()) {
            Location location = new Location(
                    snapshot.world(),
                    entry.x(),
                    entry.y(),
                    entry.z()
            );

            String gateKey = GateRecords.keyAt(gates, location);
            if (gateKey == null) continue;
            JsonObject gate = gates.getAsJsonObject(gateKey);

            GateUtils.removeDisplay(gate);
            gates.remove(gateKey);
        }

        dataManager.save();
    }

    public Map<String, JsonObject> getClipboardMetadata(UUID playerUUID) {
        Map<String, JsonObject> source = clipboardGateData.get(playerUUID);

        if (source == null || source.isEmpty()) {
            return Map.of();
        }

        Map<String, JsonObject> result = new HashMap<>();

        for (Map.Entry<String, JsonObject> entry : source.entrySet()) {
            result.put(entry.getKey(), entry.getValue().deepCopy());
        }

        return result;
    }

    /*
     * Obraca wyłącznie kierunek wyjścia bramki.
     * Obrót bloków i BlockData wykonuje WorldEdit.
     */
    public void rotateClipboardOutputs(UUID playerUUID, int degrees) {
        int normalized = Math.floorMod(degrees, 360);

        if (normalized == 0 || normalized % 90 != 0) {
            return;
        }

        Map<String, JsonObject> metadata =
                clipboardGateData.get(playerUUID);

        if (metadata == null || metadata.isEmpty()) {
            return;
        }

        int steps = normalized / 90;

        for (JsonObject gateData : metadata.values()) {
            if (!gateData.has("direction") || gateData.get("direction").isJsonNull()) {
                continue;
            }

            try {
                BlockFace face = BlockFace.valueOf(
                        gateData.get("direction").getAsString().toUpperCase()
                );

                BlockFace rotated = rotateFace(face, steps);

                gateData.addProperty("direction", rotated.name());

            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void recordChange(UUID playerUUID, JsonObject before) {
        if (before == null) {
            return;
        }

        JsonObject after = captureGateState();
        Map<String, GateChange> changes = new HashMap<>();

        Set<String> keys = new HashSet<>(before.keySet());
        keys.addAll(after.keySet());

        for (String key : keys) {
            com.google.gson.JsonElement oldValue = before.get(key);
            com.google.gson.JsonElement newValue = after.get(key);

            if (Objects.equals(oldValue, newValue)) {
                continue;
            }

            changes.put(key, new GateChange(
                    withoutDisplayUUID(oldValue),
                    withoutDisplayUUID(newValue)
            ));
        }

        if (changes.isEmpty()) {
            return;
        }

        Deque<Map<String, GateChange>> history = undoHistory.computeIfAbsent(
                playerUUID, key -> new ArrayDeque<>()
        );

        history.push(changes);
        redoHistory.remove(playerUUID);

        while (history.size() > 100) {
            history.removeLast();
        }
    }

    public void undo(UUID playerUUID) {
        Deque<Map<String, GateChange>> history = undoHistory.get(playerUUID);

        if (history == null || history.isEmpty()) {
            return;
        }

        Map<String, GateChange> changes = history.pop();

        applyChanges(changes, true);

        redoHistory.computeIfAbsent(
                playerUUID, key -> new ArrayDeque<>()
        ).push(changes);
    }

    public void redo(UUID playerUUID) {
        Deque<Map<String, GateChange>> history = redoHistory.get(playerUUID);

        if (history == null || history.isEmpty()) {
            return;
        }

        Map<String, GateChange> changes = history.pop();

        applyChanges(changes, false);

        undoHistory.computeIfAbsent(
                playerUUID, key -> new ArrayDeque<>()
        ).push(changes);
    }

    private void applyChanges(
            Map<String, GateChange> changes,
            boolean restoreBefore
    ) {
        JsonObject gates = dataManager.getGates();
        GateRecords.invalidate();

        for (Map.Entry<String, GateChange> entry : changes.entrySet()) {
            String key = entry.getKey();

            JsonObject current = gates.has(key) && gates.get(key).isJsonObject()
                    ? gates.getAsJsonObject(key)
                    : null;

            GateUtils.removeDisplay(current);

            com.google.gson.JsonElement value = restoreBefore
                    ? entry.getValue().before()
                    : entry.getValue().after();

            if (value == null) {
                gates.remove(key);
            } else {
                gates.add(key, withoutDisplayUUID(value));
            }
        }

        dataManager.save();
    }

    public void replaceClipboardMetadata(UUID playerUUID, Map<String, JsonObject> metadata) {
        Map<String, JsonObject> copy = new HashMap<>();

        if (metadata != null) {
            for (Map.Entry<String, JsonObject> entry : metadata.entrySet()) {
                copy.put(
                        entry.getKey(),
                        entry.getValue().deepCopy()
                );
            }
        }

        clipboardGateData.put(playerUUID, copy);
    }

    public Map<String, JsonObject> parseClipboardMetadata(JsonObject gates) {
        Map<String, JsonObject> result = new HashMap<>();

        if (gates == null) {
            return result;
        }

        for (Map.Entry<String, com.google.gson.JsonElement> entry
                : gates.entrySet()) {

            if (!entry.getValue().isJsonObject()) {
                continue;
            }

            result.put(
                    entry.getKey(),
                    entry.getValue().getAsJsonObject().deepCopy()
            );
        }

        return result;
    }

    public void clearClipboardMetadata(UUID playerUUID) {
        clipboardGateData.remove(playerUUID);
    }

    private com.google.gson.JsonElement withoutDisplayUUID(com.google.gson.JsonElement element) {
        if (element == null || !element.isJsonObject()) {
            return element == null ? null : element.deepCopy();
        }

        JsonObject copy = element.getAsJsonObject().deepCopy();
        copy.remove("displayUUID");
        copy.remove("hologramUUID");

        return copy;
    }

    private BlockFace rotateFace(BlockFace face, int steps) {
        BlockFace current = face;

        for (int i = 0; i < steps; i++) {
            current = switch (current) {
                case NORTH -> BlockFace.EAST;
                case EAST -> BlockFace.SOUTH;
                case SOUTH -> BlockFace.WEST;
                case WEST -> BlockFace.NORTH;
                default -> current;
            };
        }

        return current;
    }

    public LocalSession getSession(org.bukkit.entity.Player player) {
        Player actor = BukkitAdapter.adapt(player);

        return WorldEdit.getInstance()
                .getSessionManager()
                .get(actor);
    }

    public String key(int x, int y, int z) {
        return x + "_" + y + "_" + z;
    }

    public record GateEntry(
            int x,
            int y,
            int z,
            JsonObject data,
            String type
    ) {}

    public record SelectionSnapshot(
            org.bukkit.World world,
            List<GateEntry> entries
    ) {}
}