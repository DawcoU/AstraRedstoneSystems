package pl.dawcou.astrars.file.converters.file;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import pl.dawcou.astrars.AstraRS;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class MigrationUtils {
    private MigrationUtils() {}

    public static boolean ensureDirectory(AstraRS plugin, File directory) {
        if (directory.isDirectory()) return false;
        if (directory.mkdirs()) return false;
        plugin.getLogger().severe("Failed to create directory: " + directory.getAbsolutePath());
        return true;
    }

    public static JsonElement loadJson(File file) throws IOException {
        try (var reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        }
    }

    public static JsonObject loadJsonObject(File file) throws IOException {
        JsonElement parsed = loadJson(file);
        if (!parsed.isJsonObject()) throw new IOException("JSON root is not an object: " + file.getName());
        return parsed.getAsJsonObject();
    }

    public static void writeJson(Gson gson, JsonObject json, File target) throws IOException {
        Path path = target.toPath();
        Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), target.getName(), ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                gson.toJson(json, writer);
            }
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
