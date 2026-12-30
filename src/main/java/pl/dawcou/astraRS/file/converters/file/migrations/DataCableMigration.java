package pl.dawcou.astraRS.file.converters.file.migrations;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.converters.file.FileMigration;
import pl.dawcou.astraRS.file.converters.file.MigrationUtils;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

public class DataCableMigration implements FileMigration {
    private static final String OLD_TYPE = "CABLE_DATA";
    private static final String NEW_TYPE = "DATA_CABLE";

    private final File file;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public DataCableMigration(AstraRS plugin) {
        this.file = new File(plugin.getDataFolder(), "gates.json");
    }

    @Override
    public boolean needsMigration() {
        if (!file.isFile()) return false;
        try {
            JsonObject root = MigrationUtils.loadJsonObject(file);
            if (!root.has("gates") || !root.get("gates").isJsonObject()) return false;
            JsonObject gates = root.getAsJsonObject("gates");
            for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
                if (isLegacyCableDataKey(entry.getKey())) {
                    return true;
                }
                if (entry.getValue().isJsonObject() && hasLegacyTypeField(entry.getValue().getAsJsonObject())) {
                    return true;
                }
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
            Path path = file.toPath();
            JsonObject root = MigrationUtils.loadJsonObject(file);
            if (!root.has("gates") || !root.get("gates").isJsonObject()) return;

            JsonObject oldGates = root.getAsJsonObject("gates");
            JsonObject migrated = new JsonObject();
            boolean changed = false;

            for (Map.Entry<String, JsonElement> entry : oldGates.entrySet()) {
                String key = entry.getKey();
                JsonElement value = entry.getValue();
                String newKey = renameKeyIfNeeded(key);

                if (!newKey.equals(key)) {
                    changed = true;
                }

                JsonElement updatedValue = value;
                if (value != null && value.isJsonObject()) {
                    JsonObject obj = value.getAsJsonObject().deepCopy();
                    if (hasLegacyTypeField(obj)) {
                        obj.addProperty("type", NEW_TYPE);
                        changed = true;
                    }
                    updatedValue = obj;
                }

                if (migrated.has(newKey)) {
                    int suffix = 1;
                    String base = newKey.contains(":") ? newKey.substring(0, newKey.indexOf(':') + 1) : newKey + "_";
                    while (migrated.has(base + suffix)) {
                        suffix++;
                    }
                    newKey = base + suffix;
                    changed = true;
                }

                migrated.add(newKey, updatedValue);
            }

            if (!changed) return;

            root.add("gates", migrated);
            Path backup = path.resolveSibling("gates.json.cable_data.bak");
            if (!Files.exists(backup)) {
                Files.copy(path, backup);
            }
            MigrationUtils.writeJson(gson, root, file);
        } catch (IOException | RuntimeException exception) {
            throw new IllegalStateException("Data cable migration failed", exception);
        }
    }

    private boolean isLegacyCableDataKey(String key) {
        String upper = key.toUpperCase(Locale.ROOT);
        return upper.startsWith(OLD_TYPE + ":");
    }

    private String renameKeyIfNeeded(String key) {
        if (isLegacyCableDataKey(key)) {
            return NEW_TYPE + key.substring(OLD_TYPE.length());
        }
        return key;
    }

    private boolean hasLegacyTypeField(JsonObject gateObj) {
        if (!gateObj.has("type") || !gateObj.get("type").isJsonPrimitive()) return false;
        return OLD_TYPE.equalsIgnoreCase(gateObj.getAsJsonPrimitive().getAsString());
    }
}