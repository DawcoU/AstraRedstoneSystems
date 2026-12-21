package pl.dawcou.astrars.file.converters.file.migrations;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.converters.file.FileMigration;
import pl.dawcou.astrars.file.converters.file.MigrationUtils;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;

public class GateSchemaMigration implements FileMigration {
    private final File file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public GateSchemaMigration(AstraRS plugin) {
        this.file = new File(plugin.getDataFolder(), "gates.json");
    }

    @Override
    public boolean needsMigration() {
        if (!file.isFile()) return false;
        try {
            var parsed = MigrationUtils.loadJson(file);
            if (!parsed.isJsonObject()) return false;
            JsonObject root = parsed.getAsJsonObject();
            if (!root.has("gates") || !root.get("gates").isJsonObject()) return false;
            for (var entry : root.getAsJsonObject("gates").entrySet()) {
                if (!entry.getKey().contains(":") || !entry.getValue().isJsonObject()
                        || !entry.getValue().getAsJsonObject().has("loc")) return true;
            }
            return false;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public void migrate() {
        if (!file.isFile()) return;

        try {
            var path = file.toPath();
            var parsed = MigrationUtils.loadJson(file);
            if (!parsed.isJsonObject()) return;
            JsonObject root = parsed.getAsJsonObject();
            if (!root.has("gates") || !root.get("gates").isJsonObject()) return;
            JsonObject oldGates = root.getAsJsonObject("gates");
            JsonObject migrated = new JsonObject();
            // Reserve existing keys before assigning keys to legacy records.
            for (var entry : oldGates.entrySet()) {
                if (entry.getKey().contains(":") && entry.getValue().isJsonObject()
                        && entry.getValue().getAsJsonObject().has("loc")) {
                    migrated.add(entry.getKey(), entry.getValue().deepCopy());
                }
            }
            boolean changed = false;
            for (var entry : oldGates.entrySet()) {
                if (migrated.has(entry.getKey()) && entry.getValue().isJsonObject()
                        && entry.getValue().getAsJsonObject().has("loc")) continue;
                if (!entry.getValue().isJsonObject()) throw new IllegalStateException("Invalid gate " + entry.getKey());
                JsonObject gate = entry.getValue().getAsJsonObject().deepCopy();
                String[] coordinates = entry.getKey().split(",", -1);
                if (coordinates.length != 4 || !gate.has("type")) {
                    throw new IllegalStateException("Unrecognized gate " + entry.getKey());
                }
                String type = gate.remove("type").getAsString().toUpperCase(java.util.Locale.ROOT);
                JsonObject loc = new JsonObject();
                loc.addProperty("world", coordinates[0]);
                loc.addProperty("x", Integer.parseInt(coordinates[1]));
                loc.addProperty("y", Integer.parseInt(coordinates[2]));
                loc.addProperty("z", Integer.parseInt(coordinates[3]));
                gate.add("loc", loc);
                if (!gate.has("direction") && gate.has("out")) gate.add("direction", gate.remove("out"));
                if (gate.has("current_out")) gate.add("out", gate.remove("current_out"));
                int index = 1;
                while (migrated.has(type + ":" + index)) index++;
                migrated.add(type + ":" + index, gate);
                changed = true;
            }
            if (!changed) return;
            root.add("gates", migrated);
            var backup = path.resolveSibling("gates.json.old");
            if (!java.nio.file.Files.exists(backup)) java.nio.file.Files.copy(path, backup);
            MigrationUtils.writeJson(gson, root, file);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Gate schema migration failed", exception);
        }
    }
}
