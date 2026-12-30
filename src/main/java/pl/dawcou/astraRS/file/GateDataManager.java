package pl.dawcou.astraRS.file;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.MalformedJsonException;
import pl.dawcou.astraRS.AstraRS;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class GateDataManager {

    // ----------------------------------------------------------------------------------------------------
    // CONSTANTS & FIELDS
    // ----------------------------------------------------------------------------------------------------
    private static final Pattern LINE_COL_PATTERN = Pattern.compile("line (\\d+) column (\\d+)");
    private static final String GATES_SAVE_KEY = "gates";

    private final AstraRS plugin;
    private final File file;
    private final Gson gson;

    private JsonObject root;
    private JsonObject cachedRoot;
    private boolean loadedSuccessfully = false;

    private final Set<String> blockedSaves = ConcurrentHashMap.newKeySet();
    private final Object saveLock = new Object();
    private final AtomicLong saveVersion = new AtomicLong();
    private volatile long persistedVersion;

    public GateDataManager(AstraRS plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "gates.json");
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .disableHtmlEscaping()
                .create();
        this.root = new JsonObject();
    }

    // ----------------------------------------------------------------------------------------------------
    // SAFE READ METHODS
    // ----------------------------------------------------------------------------------------------------
    public String getString(String key) {
        synchronized (saveLock) {
            JsonElement element = getElementByPath(getOrLoad(), key);
            return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
        }
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        synchronized (saveLock) {
            JsonElement element = getElementByPath(getOrLoad(), key);
            if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
                return element.getAsBoolean();
            }
            return defaultValue;
        }
    }

    public int getInt(String key, int defaultValue) {
        synchronized (saveLock) {
            JsonElement element = getElementByPath(getOrLoad(), key);
            if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                return element.getAsInt();
            }
            return defaultValue;
        }
    }

    public long getLong(String key, long defaultValue) {
        synchronized (saveLock) {
            JsonElement element = getElementByPath(getOrLoad(), key);
            if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                return element.getAsLong();
            }
            return defaultValue;
        }
    }

    public boolean has(String key) {
        synchronized (saveLock) {
            return getElementByPath(getOrLoad(), key) != null;
        }
    }

    public JsonObject getJsonObject(String key) {
        synchronized (saveLock) {
            JsonElement element = getElementByPath(getOrLoad(), key);
            if (element != null && element.isJsonObject()) {
                return element.getAsJsonObject().deepCopy();
            }
            return null;
        }
    }

    public JsonElement getElement(String key) {
        synchronized (saveLock) {
            JsonElement element = getElementByPath(getOrLoad(), key);
            return element == null ? null : element.deepCopy();
        }
    }

    public JsonElement getElement(JsonObject object, String field) {
        synchronized (saveLock) {
            JsonElement element = object == null ? null : object.get(field);
            return element == null ? null : element.deepCopy();
        }
    }

    public boolean has(JsonObject object, String field) {
        synchronized (saveLock) {
            return object != null && object.has(field);
        }
    }

    public String getString(JsonObject object, String field, String defaultValue) {
        JsonElement element = getElement(object, field);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : defaultValue;
    }

    public boolean getBoolean(JsonObject object, String field, boolean defaultValue) {
        JsonElement element = getElement(object, field);
        return element != null && element.isJsonPrimitive()
                && element.getAsJsonPrimitive().isBoolean()
                ? element.getAsBoolean() : defaultValue;
    }

    public int getInt(JsonObject object, String field, int defaultValue) {
        JsonElement element = getElement(object, field);
        return element != null && element.isJsonPrimitive()
                && element.getAsJsonPrimitive().isNumber()
                ? element.getAsInt() : defaultValue;
    }

    public long getLong(JsonObject object, String field, long defaultValue) {
        JsonElement element = getElement(object, field);
        return element != null && element.isJsonPrimitive()
                && element.getAsJsonPrimitive().isNumber()
                ? element.getAsLong() : defaultValue;
    }

    public double getDouble(JsonObject object, String field, double defaultValue) {
        JsonElement element = getElement(object, field);
        return element != null && element.isJsonPrimitive()
                && element.getAsJsonPrimitive().isNumber()
                ? element.getAsDouble() : defaultValue;
    }

    // ----------------------------------------------------------------------------------------------------
    // SAFE WRITE & REMOVE METHODS
    // ----------------------------------------------------------------------------------------------------
    public void set(String key, String value) {
        if (value == null) {
            remove(key);
            return;
        }
        set(key, new JsonPrimitive(value));
    }

    public void set(String key, Number value) {
        if (value == null) {
            remove(key);
            return;
        }
        set(key, new JsonPrimitive(value));
    }

    public void set(String key, Boolean value) {
        if (value == null) {
            remove(key);
            return;
        }
        set(key, new JsonPrimitive(value));
    }

    public void set(String key, JsonElement element) {
        synchronized (saveLock) {
            JsonObject current = getOrLoad();
            if (element == null || element.isJsonNull()) {
                removeInternal(current, key);
            } else {
                putInternal(current, key, element.deepCopy());
            }
            cachedRoot = current.deepCopy();
            saveAsyncInternal(current);
        }
    }

    public void remove(String key) {
        synchronized (saveLock) {
            JsonObject current = getOrLoad();
            removeInternal(current, key);
            cachedRoot = current.deepCopy();
            saveAsyncInternal(current);
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // EXPLICIT KEY METHODS (FOR KEYS CONTAINING DOTS OR SPECIAL CHARACTERS)
    // ----------------------------------------------------------------------------------------------------
    public int getIntExplicit(int defaultValue, String... keys) {
        JsonElement element = getElementExplicit(keys);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsInt();
        }
        return defaultValue;
    }

    public long getLongExplicit(long defaultValue, String... keys) {
        JsonElement element = getElementExplicit(keys);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            return element.getAsLong();
        }
        return defaultValue;
    }

    public boolean getBooleanExplicit(boolean defaultValue, String... keys) {
        JsonElement element = getElementExplicit(keys);
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
            return element.getAsBoolean();
        }
        return defaultValue;
    }

    public String getStringExplicit(String... keys) {
        JsonElement element = getElementExplicit(keys);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : null;
    }

    public JsonElement getElementExplicit(String... keys) {
        synchronized (saveLock) {
            JsonElement element = getElementExplicitInternal(getOrLoad(), keys);
            return element == null ? null : element.deepCopy();
        }
    }

    public void setExplicit(Object value, String... keys) {
        synchronized (saveLock) {
            JsonObject current = getOrLoad();
            Object safeValue = value instanceof JsonElement jsonElement
                    ? jsonElement.deepCopy()
                    : value;

            if (setExplicitInternal(current, safeValue, keys)) {
                cachedRoot = current.deepCopy();
                saveAsyncInternal(current);
            }
        }
    }

    public void removeExplicit(String... keys) {
        synchronized (saveLock) {
            JsonObject current = getOrLoad();
            if (removeExplicitInternal(current, keys)) {
                cachedRoot = current.deepCopy();
                saveAsyncInternal(current);
            }
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // GATE RECORD METHODS
    // ----------------------------------------------------------------------------------------------------
    public void setGateField(String gateKey, String field, Object value) {
        setExplicit(value, GATES_SAVE_KEY, gateKey, field);
    }

    public void setGateField(JsonObject gate, String field, Object value) {
        if (gate == null || field == null) return;
        synchronized (saveLock) {
            if (value == null) gate.add(field, com.google.gson.JsonNull.INSTANCE);
            else if (value instanceof JsonElement element) gate.add(field, element.deepCopy());
            else if (value instanceof Boolean bool) gate.addProperty(field, bool);
            else if (value instanceof Number number) gate.addProperty(field, number);
            else gate.addProperty(field, value.toString());
            JsonObject current = getOrLoad();
            cachedRoot = current.deepCopy();
            saveAsyncInternal(current);
        }
    }

    public void removeGateField(String gateKey, String field) {
        removeExplicit(GATES_SAVE_KEY, gateKey, field);
    }

    public void removeGateField(JsonObject gate, String field) {
        if (gate == null || field == null) return;
        synchronized (saveLock) {
            gate.remove(field);
            JsonObject current = getOrLoad();
            cachedRoot = current.deepCopy();
            saveAsyncInternal(current);
        }
    }

    public void setGate(String gateKey, JsonObject gate) {
        setExplicit(gate, GATES_SAVE_KEY, gateKey);
    }

    public void removeGate(String gateKey) {
        removeExplicit(GATES_SAVE_KEY, gateKey);
    }

    // ----------------------------------------------------------------------------------------------------
    // INITIALIZATION & I/O
    // ----------------------------------------------------------------------------------------------------
    public void load() {
        synchronized (saveLock) {
            if (!file.exists()) {
                this.root = new JsonObject();
                this.cachedRoot = root.deepCopy();
                this.loadedSuccessfully = true;
                blockedSaves.remove(GATES_SAVE_KEY);
                if (file.getParentFile() != null) {
                    file.getParentFile().mkdirs();
                }

                saveAndWait();
                return;
            }

            this.root = loadFromFile();
            if (!blockedSaves.contains(GATES_SAVE_KEY)) {
                this.cachedRoot = root.deepCopy();
                this.loadedSuccessfully = true;
                this.persistedVersion = saveVersion.incrementAndGet();
            } else {
                this.loadedSuccessfully = false;
            }
        }
    }

    public void reload() {
        synchronized (saveLock) {
            JsonObject cachedData = cachedRoot != null
                    ? cachedRoot.deepCopy()
                    : (root != null ? root.deepCopy() : null);

            if (blockedSaves.contains(GATES_SAVE_KEY)) {
                return;
            }

            long currentVersion = saveVersion.get();

            if (cachedData != null
                    && persistedVersion < currentVersion
                    && !blockedSaves.contains(GATES_SAVE_KEY)) {

                if (saveToFile(cachedData)) {
                    persistedVersion = currentVersion;
                } else {
                    saveVersion.incrementAndGet();
                    this.root = cachedData;
                    this.cachedRoot = cachedData.deepCopy();
                    return;
                }
            }

            long reloadVersion = saveVersion.incrementAndGet();

            this.root = cachedData != null ? cachedData : new JsonObject();
            this.root = loadFromFile();

            if (!blockedSaves.contains(GATES_SAVE_KEY)) {
                this.cachedRoot = this.root.deepCopy();
                this.loadedSuccessfully = true;
                this.persistedVersion = reloadVersion;
            } else {
                this.loadedSuccessfully = false;
            }
        }
    }

    public void save() {
        saveAndWait();
    }

    public boolean saveAndWait() {
        synchronized (saveLock) {
            if (root == null) return false;

            long version = saveVersion.incrementAndGet();
            JsonObject copy = root.deepCopy();

            if (version != saveVersion.get()) {
                return false;
            }

            if (saveToFile(copy)) {
                cachedRoot = copy.deepCopy();
                persistedVersion = version;
                return true;
            }

            return false;
        }
    }

    private JsonObject getOrLoad() {
        if (root == null) {
            root = loadFromFile();
            if (!blockedSaves.contains(GATES_SAVE_KEY)) {
                cachedRoot = root.deepCopy();
                loadedSuccessfully = true;
            }
        }
        return root;
    }

    private JsonObject loadFromFile() {
        if (!file.exists()) {
            blockedSaves.remove(GATES_SAVE_KEY);
            return new JsonObject();
        }

        try (BufferedReader reader = Files.newBufferedReader(
                file.toPath(),
                StandardCharsets.UTF_8
        )) {
            JsonElement parsed = JsonParser.parseReader(reader);

            if (parsed != null && parsed.isJsonObject()) {
                blockedSaves.remove(GATES_SAVE_KEY);
                return parsed.getAsJsonObject();
            }

            plugin.getLogger().severe(
                    "File '" + file.getName()
                            + "' does not contain a valid JSON Object!"
            );

            return recoverCorruptedFile();

        } catch (JsonParseException e) {
            logFormattedJsonError(e);
            return recoverCorruptedFile();

        } catch (IOException e) {
            blockedSaves.add(GATES_SAVE_KEY);

            plugin.getLogger().severe(
                    "Could not read '" + file.getName()
                            + "': " + e.getMessage()
            );

            return cachedRoot != null
                    ? cachedRoot.deepCopy()
                    : new JsonObject();
        }
    }

    private boolean saveToFile(JsonObject json) {
        if (!loadedSuccessfully || blockedSaves.contains(GATES_SAVE_KEY)) {
            plugin.getLogger().warning(
                    "Save skipped! Gate data file is unavailable or corrupted."
            );
            return false;
        }

        try (BufferedWriter writer = Files.newBufferedWriter(
                file.toPath(),
                StandardCharsets.UTF_8
        )) {
            gson.toJson(json, writer);
            return true;

        } catch (IOException e) {
            plugin.getLogger().severe(
                    "Could not save gate data: " + e.getMessage()
            );
            return false;
        }
    }

    private void saveAsyncInternal(JsonObject current) {
        JsonObject copy = current.deepCopy();
        long version = saveVersion.incrementAndGet();

        if (!plugin.isEnabled()) {
            if (version == saveVersion.get() && saveToFile(copy)) {
                persistedVersion = version;
            }
            return;
        }

        plugin.getSchedulerManager().runAsync(() -> {
            synchronized (saveLock) {
                if (version != saveVersion.get()) {
                    return;
                }

                if (saveToFile(copy)) {
                    persistedVersion = version;
                }
            }
        });
    }

    // ----------------------------------------------------------------------------------------------------
    // INTERNAL PATH HELPERS
    // ----------------------------------------------------------------------------------------------------
    private JsonElement getElementByPath(JsonObject source, String path) {
        if (source == null || path == null || path.isEmpty()) return null;
        if (!path.contains(".")) {
            return source.get(path);
        }

        String[] parts = path.split("\\.");
        JsonElement current = source;
        for (String part : parts) {
            if (current == null || !current.isJsonObject()) return null;
            current = current.getAsJsonObject().get(part);
        }
        return current;
    }

    private JsonObject getTargetObject(JsonObject source, String parentPath, boolean create) {
        String[] parts = parentPath.split("\\.");
        JsonObject current = source;
        for (String part : parts) {
            JsonElement next = current.get(part);
            if (next == null || !next.isJsonObject()) {
                if (!create) return null;
                JsonObject created = new JsonObject();
                current.add(part, created);
                current = created;
            } else {
                current = next.getAsJsonObject();
            }
        }
        return current;
    }

    private void putInternal(JsonObject source, String key, JsonElement value) {
        if (!key.contains(".")) {
            source.add(key, value);
        } else {
            String parentPath = key.substring(0, key.lastIndexOf('.'));
            String finalKey = key.substring(key.lastIndexOf('.') + 1);
            JsonObject parent = getTargetObject(source, parentPath, true);
            if (parent != null) {
                parent.add(finalKey, value);
            }
        }
    }

    private void removeInternal(JsonObject source, String key) {
        if (!key.contains(".")) {
            source.remove(key);
        } else {
            String parentPath = key.substring(0, key.lastIndexOf('.'));
            String finalKey = key.substring(key.lastIndexOf('.') + 1);
            JsonObject parent = getTargetObject(source, parentPath, false);
            if (parent != null) {
                parent.remove(finalKey);
            }
        }
    }

    private JsonElement getElementExplicitInternal(JsonObject source, String... keys) {
        if (source == null || keys == null || keys.length == 0) return null;
        JsonElement current = source;
        for (String key : keys) {
            if (key == null || current == null || !current.isJsonObject()) return null;
            current = current.getAsJsonObject().get(key);
        }
        return current;
    }

    private boolean setExplicitInternal(JsonObject source, Object value, String... keys) {
        if (source == null || keys == null || keys.length == 0) return false;
        JsonObject current = source;
        for (int i = 0; i < keys.length - 1; i++) {
            String key = keys[i];
            if (key == null) return false;
            JsonElement next = current.get(key);
            if (next == null || !next.isJsonObject()) {
                if (value == null) return false;
                JsonObject created = new JsonObject();
                current.add(key, created);
                current = created;
            } else {
                current = next.getAsJsonObject();
            }
        }

        String finalKey = keys[keys.length - 1];
        if (finalKey == null) return false;

        if (value == null) {
            return current.remove(finalKey) != null;
        }
        if (value instanceof JsonElement jsonElement) {
            current.add(finalKey, jsonElement);
        } else if (value instanceof String str) {
            current.addProperty(finalKey, str);
        } else if (value instanceof Number num) {
            current.addProperty(finalKey, num);
        } else if (value instanceof Boolean bool) {
            current.addProperty(finalKey, bool);
        } else {
            current.addProperty(finalKey, String.valueOf(value));
        }
        return true;
    }

    private boolean removeExplicitInternal(JsonObject source, String... keys) {
        return setExplicitInternal(source, null, keys);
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

    private JsonObject recoverCorruptedFile() {
        blockedSaves.add(GATES_SAVE_KEY);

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
            this.loadedSuccessfully = false;

            plugin.getLogger().severe(
                    "CRITICAL: Could not quarantine corrupted file '"
                            + file.getName() + "': " + e.getMessage()
            );

            return cachedData != null ? cachedData : new JsonObject();
        }

        JsonObject recoveredData = cachedData != null
                ? cachedData
                : new JsonObject();

        try (BufferedWriter writer = Files.newBufferedWriter(
                file.toPath(),
                StandardCharsets.UTF_8
        )) {
            gson.toJson(recoveredData, writer);

            blockedSaves.remove(GATES_SAVE_KEY);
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

            return recoveredData;

        } catch (IOException e) {
            blockedSaves.add(GATES_SAVE_KEY);
            this.loadedSuccessfully = false;

            plugin.getLogger().severe(
                    "CRITICAL: Could not create replacement file '"
                            + file.getName() + "': " + e.getMessage()
            );

            return recoveredData;
        }
    }

    // ----------------------------------------------------------------------------------------------------
    // COMPATIBILITY GETTERS FOR EXISTING GATE CLASSES
    // ----------------------------------------------------------------------------------------------------
    public JsonObject getRoot() {
        synchronized (saveLock) {
            return getOrLoad();
        }
    }

    public JsonObject getGates() {
        synchronized (saveLock) {
            JsonObject current = getOrLoad();
            if (!current.has("gates") || !current.get("gates").isJsonObject()) {
                current.add("gates", new JsonObject());
            }
            return current.getAsJsonObject("gates");
        }
    }

    public JsonObject getGate(String key) {
        synchronized (saveLock) {
            JsonObject gates = getGates();
            if (gates.has(key) && gates.get(key).isJsonObject()) {
                return gates.getAsJsonObject(key);
            }
            return null;
        }
    }

    public String nextGateKey(String type) {
        synchronized (saveLock) {
            String prefix = type.toUpperCase(java.util.Locale.ROOT) + ":";
            int index = 1;
            JsonObject gates = getGates();
            while (gates.has(prefix + index)) index++;
            return prefix + index;
        }
    }

    public boolean isLoadedSuccessfully() {
        return loadedSuccessfully;
    }
}
