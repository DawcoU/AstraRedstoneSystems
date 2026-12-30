package pl.dawcou.astraRS.worldedit.data;

import com.google.gson.JsonObject;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class WorldEditGateData {
    public record Template(String type, JsonObject data) {
        Template copy() { return new Template(type, clean(data)); }
    }

    public record Entry(String key, Template template) {}
    public record Delta(World world, Map<BlockVector3, Entry> before, Map<BlockVector3, Entry> after) {}

    private final AstraRS plugin;

    private final GateDataManager manager;

    private final Map<Clipboard, Map<BlockVector3, Template>> clipboards = new WeakHashMap<>();

    private final Map<EditSession, Delta> history = new WeakHashMap<>();

    public WorldEditGateData(AstraRS plugin, GateDataManager manager) {
        this.plugin = plugin;

        this.manager = manager;
    }

    // --------------------------------------------------
    // Gate snapshots and clipboard metadata
    // --------------------------------------------------

    public static JsonObject clean(JsonObject data) {
        JsonObject copy = data.deepCopy();

        copy.remove("displayUUID");

        copy.remove("hologramUUID");

        return copy;
    }

    public LocalSession getSession(Player player) {
        return WorldEdit.getInstance().getSessionManager().get(BukkitAdapter.adapt(player));
    }

    public Map<BlockVector3, Entry> entries(World world, Region region) {
        Map<BlockVector3, Entry> result = new HashMap<>();

        for (var item : manager.getGates().entrySet()) {
            JsonObject data = manager.getGate(item.getKey());
            if (data == null) continue;

            Location loc = GateRecords.location(data);

            if (loc == null || !world.equals(loc.getWorld())) {
                continue;
            }

            BlockVector3 pos = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());

            if (region != null && !region.contains(pos)) {
                continue;
            }

            result.put(pos, new Entry(item.getKey(), new Template(GateRecords.type(item.getKey()), clean(data))));
        }

        return result;
    }

    public Map<BlockVector3, String> keys(World world) {
        Map<BlockVector3, String> result = new HashMap<>();

        for (var item : manager.getGates().entrySet()) {
            JsonObject gate = manager.getGate(item.getKey());
            if (gate == null) continue;
            Location loc = GateRecords.location(gate);

            if (loc != null && world.equals(loc.getWorld()))
                result.put(BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()), item.getKey());
        }

        return result;
    }

    public void attach(Clipboard clipboard, Map<BlockVector3, Template> templates) {
        Map<BlockVector3, Template> copy = new HashMap<>();

        templates.forEach((pos, value) -> copy.put(pos, value.copy()));

        clipboards.put(clipboard, copy);
    }

    public Map<BlockVector3, Template> templates(Clipboard clipboard) {
        Map<BlockVector3, Template> result = new HashMap<>();

        clipboards.getOrDefault(clipboard, Map.of()).forEach((pos, value) -> result.put(pos, value.copy()));

        return result;
    }

    // --------------------------------------------------
    // Apply edits and restore history
    // --------------------------------------------------

    private void remove(String key) {
        JsonObject data = manager.getGate(key);
        if (data == null) return;

        GateUtils.onGateDataRemoved(plugin, key, data);

        GateUtils.removeGateHologram(data);

        GateUtils.removeDisplay(data);

        manager.removeGate(key);

        GateRecords.invalidate();
    }

    private Entry add(World world, BlockVector3 pos, String preferredKey, Template template) {
        JsonObject copy = clean(template.data());

        String key = preferredKey != null && manager.getGate(preferredKey) == null
                ? preferredKey : manager.nextGateKey(template.type());

        if (copy.has("id") && !copy.get("id").isJsonNull()) {
            String id = copy.get("id").getAsString();

            if (!plugin.getDeviceRegistry().isIdAvailable(id)) {
                copy.addProperty("id", plugin.getDeviceRegistry().generateId(template.type()));
            }
        }

        GateRecords.setLocation(copy, new Location(world, pos.x(), pos.y(), pos.z()));

        manager.setGate(key, copy);

        GateRecords.invalidate();

        return new Entry(key, new Template(template.type(), clean(copy)));
    }

    public Delta apply(World world, Set<BlockVector3> touched, Map<BlockVector3, Template> replacements) {
        Map<BlockVector3, Entry> before = new HashMap<>();

        Map<BlockVector3, Entry> after = new HashMap<>();

        Map<BlockVector3, String> keys = keys(world);

        for (BlockVector3 pos : touched) {
            String current = keys.get(pos);

            if (current != null) {
                JsonObject currentData = manager.getGate(current);

                before.put(pos, new Entry(current, new Template(GateRecords.type(current), clean(currentData))));

                remove(current);
            }
        }

        for (BlockVector3 pos : touched) {
            Template replacement = replacements.get(pos);

            if (replacement != null) {
                after.put(pos, add(world, pos, null, replacement));
            }
        }

        if (!touched.isEmpty()) {
            manager.save();
        }

        return new Delta(world, before, after);
    }

    public void remember(EditSession session, Delta delta) {
        if (session.size() > 0) {
            history.put(session, delta);
        }
    }

    public void restore(EditSession session, boolean undo) {
        Delta delta = history.get(session);

        if (delta == null) {
            return;
        }

        Map<BlockVector3, Entry> target = undo ? delta.before() : delta.after();

        Set<BlockVector3> positions = new HashSet<>(delta.before().keySet());

        positions.addAll(delta.after().keySet());

        Map<BlockVector3, String> keys = keys(delta.world());

        for (BlockVector3 pos : positions) {
            String key = keys.get(pos);

            if (key != null) {
                remove(key);
            }
        }

        target.forEach((pos, entry) -> add(delta.world(), pos, entry.key(), entry.template()));

        manager.save();
    }

    // --------------------------------------------------
    // Schematic metadata
    // --------------------------------------------------

    public JsonObject exportMetadata(Clipboard clipboard,
            Map<BlockVector3, Template> templates) {
        JsonObject result = new JsonObject();

        BlockVector3 origin = clipboard.getOrigin();

        templates.forEach((pos, template) -> {
            BlockVector3 relative = pos.subtract(origin);

            result.add(relative.x() + "_" + relative.y() + "_" + relative.z() + ":" + template.type(), clean(template.data()));
        });

        return result;
    }

    public Map<BlockVector3, Template> importMetadata(Clipboard clipboard, JsonObject json) {
        Map<BlockVector3, Template> result = new HashMap<>();

        if (json == null) {
            return result;
        }

        for (var entry : json.entrySet()) {
            try {
                String[] parts = entry.getKey().split(":", 2);

                String[] xyz = parts[0].split("_");

                if (parts.length != 2 || parts[1].isBlank() || xyz.length != 3 || !entry.getValue().isJsonObject()) {
                    throw new IllegalArgumentException();
                }

                BlockVector3 pos = clipboard.getOrigin().add(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2]));

                if (!clipboard.getRegion().contains(pos)
                        || clipboard.getBlock(pos).getBlockType().getMaterial().isAir()) {
                    throw new IllegalArgumentException();
                }

                if (result.put(pos, new Template(parts[1], clean(entry.getValue().getAsJsonObject()))) != null) {
                    throw new IllegalArgumentException();
                }
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid AstraRS schematic gate: " + entry.getKey(), e);
            }
        }

        return result;
    }
}
