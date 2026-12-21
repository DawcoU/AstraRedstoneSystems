package pl.dawcou.astrars.file;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.stream.MalformedJsonException;
import pl.dawcou.astrars.AstraRS;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GateDataManager {

    // ----------------------------------------------------------------------------------------------------
    // CONSTANTS & FIELDS
    // ----------------------------------------------------------------------------------------------------
    private static final Pattern LINE_COL_PATTERN = Pattern.compile("line (\\d+) column (\\d+)");

    private final AstraRS plugin;
    private final File file;
    private final Gson gson;

    private JsonObject root;
    private JsonObject cachedRoot;
    private boolean loadedSuccessfully = false;

    public GateDataManager(AstraRS plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "gates.json");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        this.root = new JsonObject();
    }

    // ----------------------------------------------------------------------------------------------------
    // INITIALIZATION & I/O
    // ----------------------------------------------------------------------------------------------------
    public void load() {
        if (!file.exists()) {
            this.root = new JsonObject();
            this.loadedSuccessfully = true;
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }

            save();
            return;
        }

        try (BufferedReader reader = Files.newBufferedReader(
                file.toPath(),
                StandardCharsets.UTF_8
        )) {
            JsonElement parsed = JsonParser.parseReader(reader);

            if (parsed != null && parsed.isJsonObject()) {
                this.root = parsed.getAsJsonObject();
                this.cachedRoot = root.deepCopy();
                this.loadedSuccessfully = true;
                return;
            }

            plugin.getLogger().severe(
                    "File '" + file.getName()
                            + "' does not contain a valid JSON Object!"
            );

            recoverCorruptedFile();

        } catch (JsonParseException e) {
            logFormattedJsonError(e);
            recoverCorruptedFile();

        } catch (IOException e) {
            this.loadedSuccessfully = false;

            plugin.getLogger().severe(
                    "Could not read '" + file.getName()
                            + "': " + e.getMessage()
            );
        }
    }

    public void save() {
        if (!loadedSuccessfully) {
            plugin.getLogger().warning(
                    "Save skipped! "
                            + "Gate data file is unavailable or corrupted."
            );
            return;
        }

        synchronized (this) {
            try (BufferedWriter writer = Files.newBufferedWriter(
                    file.toPath(),
                    StandardCharsets.UTF_8
            )) {
                gson.toJson(root, writer);
                cachedRoot = root.deepCopy();

            } catch (IOException e) {
                plugin.getLogger().severe(
                        "Could not save gate data: " + e.getMessage()
                );
            }
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // ERROR LOGGING HELPERS
    // ----------------------------------------------------------------------------------------------------
    private void logFormattedJsonError(JsonParseException e) {
        String message = e.getMessage();
        int line = -1;
        int column = -1;

        if (message != null) {
            Matcher matcher = LINE_COL_PATTERN.matcher(message);
            if (matcher.find()) {
                line = Integer.parseInt(matcher.group(1));
                column = Integer.parseInt(matcher.group(2));
            }
        }

        Throwable cause = e.getCause();
        if ((line == -1 || column == -1) && cause instanceof MalformedJsonException) {
            String causeMsg = cause.getMessage();
            if (causeMsg != null) {
                Matcher matcher = LINE_COL_PATTERN.matcher(causeMsg);
                if (matcher.find()) {
                    line = Integer.parseInt(matcher.group(1));
                    column = Integer.parseInt(matcher.group(2));
                }
            }
        }

        String details = extractErrorDetails(cause != null ? cause.getMessage() : message);

        plugin.getLogger().severe("==================================================");
        plugin.getLogger().severe("Failed to parse '" + file.getName() + "'!");

        if (line != -1 && column != -1) {
            plugin.getLogger().severe("  -> Syntax error at Line: " + line + ", Column: " + column);
        } else {
            plugin.getLogger().severe("  -> Syntax error location could not be calculated precisely.");
        }
        plugin.getLogger().severe("  -> Issue details: " + details);
        plugin.getLogger().severe("  -> Attempting to quarantine corrupted file...");
        plugin.getLogger().severe("==================================================");
    }

    private String extractErrorDetails(String rawMessage) {
        if (rawMessage == null || rawMessage.isEmpty()) {
            return "Malformed JSON syntax or invalid structure.";
        }

        if (rawMessage.contains("setStrictness") || rawMessage.contains("LENIENT")) {
            return "Invalid JSON header structure. Missing opening '{' or malformed root key.";
        } else if (rawMessage.contains("Expected name")) {
            return "Missing key or quote in JSON object structure.";
        } else if (rawMessage.contains("Unterminated object")) {
            return "Missing closing curly bracket '}' at end of object.";
        } else if (rawMessage.contains("Unterminated array")) {
            return "Missing closing square bracket ']' at end of array.";
        } else if (rawMessage.contains("Expected ':'")) {
            return "Missing colon ':' between key and value.";
        } else if (rawMessage.contains("Unterminated string")) {
            return "String quote '\"' was left unclosed.";
        } else if (rawMessage.contains("Expected value")) {
            return "Missing value or trailing comma ',' found.";
        }

        int atIndex = rawMessage.indexOf(" at line");
        if (atIndex != -1) {
            return rawMessage.substring(0, atIndex).trim();
        }

        return rawMessage;
    }

    private void recoverCorruptedFile() {
        JsonObject cachedData = cachedRoot != null
                ? cachedRoot.deepCopy()
                : null;

        File corruptedFile = new File(
                file.getParentFile(),
                file.getName() + ".corrupted"
        );

        int backupNumber = 1;

        while (corruptedFile.exists()) {
            corruptedFile = new File(
                    file.getParentFile(),
                    "gates-" + backupNumber + ".json.corrupted"
            );

            backupNumber++;
        }

        try {
            try {
                Files.move(
                        file.toPath(),
                        corruptedFile.toPath(),
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(file.toPath(), corruptedFile.toPath());
            }

        } catch (IOException e) {
            this.root = cachedData != null
                    ? cachedData
                    : new JsonObject();

            this.loadedSuccessfully = false;

            plugin.getLogger().severe(
                    "CRITICAL: Could not quarantine corrupted file '"
                            + file.getName() + "': " + e.getMessage()
            );

            return;
        }

        JsonObject recoveredData = cachedData != null
                ? cachedData
                : new JsonObject();

        try (BufferedWriter writer = Files.newBufferedWriter(
                file.toPath(),
                StandardCharsets.UTF_8
        )) {
            gson.toJson(recoveredData, writer);

            this.root = recoveredData;
            this.cachedRoot = recoveredData.deepCopy();
            this.loadedSuccessfully = true;

            if (cachedData != null) {
                plugin.getLogger().warning(
                        "Corrupted file '" + file.getName()
                                + "' was quarantined. "
                                + "Gate data has been restored from cache."
                );
            } else {
                plugin.getLogger().severe(
                        "CRITICAL DATA LOSS WARNING: "
                                + "Corrupted file '" + file.getName()
                                + "' was quarantined, but no cached data was available. "
                                + "A new empty JSON file has been created. "
                                + "Original data is preserved in '"
                                + corruptedFile.getName() + "'."
                );
            }

        } catch (IOException e) {
            this.root = recoveredData;
            this.loadedSuccessfully = false;

            plugin.getLogger().severe(
                    "CRITICAL: Could not create replacement file '"
                            + file.getName() + "': " + e.getMessage()
            );
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // GETTERS & SETTERS FOR JSON OBJECTS
    // ----------------------------------------------------------------------------------------------------
    public JsonObject getRoot() {
        return root;
    }

    public JsonObject getGates() {
        if (!root.has("gates") || !root.get("gates").isJsonObject()) {
            root.add("gates", new JsonObject());
        }
        return root.getAsJsonObject("gates");
    }

    public JsonObject getGate(String key) {
        JsonObject gates = getGates();
        if (gates.has(key) && gates.get(key).isJsonObject()) {
            return gates.getAsJsonObject(key);
        }
        return null;
    }

    public boolean isLoadedSuccessfully() {
        return loadedSuccessfully;
    }
}
