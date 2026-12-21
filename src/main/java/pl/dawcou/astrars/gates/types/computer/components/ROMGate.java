package pl.dawcou.astrars.gates.types.computer.components;

import pl.dawcou.astrars.gates.data.GateRecords;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.utils.GateUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class ROMGate {

    private static final String DEFAULT_SCRIPT =
            "LOAD R1 10 # Loads value into R1\n" +
                    "LOAD R2 20 # Loads value into R2\n" +
                    "DELETE R1 # Clears register R1\n" +
                    "ADD R1, R2 # Adds R1 and R2, stores result in SCORE\n" +
                    "SUB R1, R2 # Subtracts R2 from R1, stores result in SCORE\n" +
                    "WRITE SCORE TO R3 # Writes SCORE result into register R3\n";

    private final AstraRS plugin;
    private final Path scriptsFolder;

    public ROMGate(AstraRS plugin) {
        this.plugin = plugin;
        this.scriptsFolder = plugin.getDataFolder().toPath().resolve("scripts").toAbsolutePath().normalize();

        createScriptsFolder();
    }

    // --------------------------------------------------
    // FOLDER SKRYPTÓW
    // --------------------------------------------------

    public Path getScriptsFolder() {
        return scriptsFolder;
    }

    private void createScriptsFolder() {
        try {
            Files.createDirectories(scriptsFolder);

            Path exampleFile = scriptsFolder.resolve("example.ars");

            if (Files.notExists(exampleFile)) {
                Files.writeString(exampleFile, DEFAULT_SCRIPT, StandardCharsets.UTF_8);
            }
        } catch (IOException exception) {
            plugin.getLogger().warning(
                    "Could not initialize scripts directory: " + exception.getMessage()
            );
        }
    }

    // --------------------------------------------------
    // WCZYTYWANIE PROGRAMU
    // --------------------------------------------------

    public boolean uploadProgram(Player player, String fileName) {
        if (!fileName.toLowerCase(Locale.ROOT).endsWith(".ars")) {
            sendUploadMessage(player, "computer.upload.invalid-extension");
            return false;
        }

        if (fileName.contains("/") || fileName.contains("\\")) {
            sendUploadMessage(player, "computer.upload.invalid-path");
            return false;
        }

        // Sprawdzamy, na jaki blok patrzy gracz.
        Block target = player.getTargetBlockExact(5);

        if (target == null) {
            sendUploadMessage(player, "computer.upload.no-target");
            return false;
        }

        GateDataManager manager = plugin.getGateDataManager();

        String key = GateRecords.keyAt(manager.getGates(), target.getLocation());
        JsonObject gateObj = key == null ? null : manager.getGate(key);

        if (gateObj == null || !"ROM".equals(GateRecords.type(key))) {
            sendUploadMessage(player, "computer.upload.not-rom");
            return false;
        }

        // Sprawdzamy i przygotowujemy folder skryptów.
        try {
            Files.createDirectories(scriptsFolder);
        } catch (IOException exception) {
            sendUploadMessage(player, "computer.upload.directory-error");

            plugin.getLogger().warning(
                    "Could not access scripts directory: " + exception.getMessage()
            );
            return false;
        }

        // Odczytujemy plik z folderu scripts.
        Path file = scriptsFolder.resolve(fileName).normalize();

        if (!file.startsWith(scriptsFolder)) {
            sendUploadMessage(player, "computer.upload.invalid-path");
            return false;
        }

        if (!Files.isRegularFile(file)) {
            sendUploadMessage(player, "computer.upload.file-not-found",
                    "%file%", fileName);
            return false;
        }

        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);

            JsonArray code = new JsonArray();

            for (String line : lines) {
                if (line.trim().isEmpty()) {
                    continue;
                }

                code.add(line);
            }

            String programName = fileName.substring(0, fileName.length() - 4);

            JsonObject program = new JsonObject();
            program.addProperty("name", programName);
            program.addProperty("format", 1);
            program.add("code", code);

            gateObj.add("program", program);

            plugin.saveGates();

            sendUploadMessage(player, "computer.upload.success",
                    "%name%", programName);

            sendUploadMessage(player, "computer.upload.instruction-count",
                    "%count%", String.valueOf(code.size()));

            return true;

        } catch (IOException exception) {
            sendUploadMessage(player, "computer.upload.read-error");

            plugin.getLogger().warning(
                    "Could not upload ROM program " + fileName + ": " + exception.getMessage()
            );
            return false;
        }
    }

    // --------------------------------------------------
    // WIADOMOŚCI
    // --------------------------------------------------

    private void sendUploadMessage(Player player, String path, String... replacements) {
        String message = plugin.getLanguageManager().getWithPrefix(path);

        for (int i = 0; i + 1 < replacements.length; i += 2) {
            message = message.replace(replacements[i], replacements[i + 1]);
        }

        player.sendMessage(message);
    }
}